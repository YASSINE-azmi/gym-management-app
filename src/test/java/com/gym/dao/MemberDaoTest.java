package com.gym.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.model.Member;
import com.gym.model.MemberOverview;
import com.gym.model.Payment;
import com.gym.model.Plan;
import com.gym.model.Subscription;
import com.gym.model.UnpaidSubscription;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Members, subscriptions and payments together, since the overview query joins all three. */
class MemberDaoTest {

    private final MemberDao members = new MemberDao();
    private final SubscriptionDao subscriptions = new SubscriptionDao();
    private final PaymentDao payments = new PaymentDao();
    private int planId;

    @BeforeEach
    void setUp(@TempDir Path dir) throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("test.db"));
        planId = new PlanDao().insert(new Plan(null, "Monthly", 30, 250));
    }

    private static Member member(String first, String last, String phone) {
        return new Member(null, first, last, phone, null, null, null, LocalDate.of(2026, 12, 1), null);
    }

    private Subscription sub(int memberId, LocalDate start, LocalDate end) {
        return new Subscription(null, memberId, planId, start, end, 250);
    }

    @Test
    void insertUpdateAndOverviewWithoutSubscription() throws Exception {
        int id = members.insert(member("Sara", "Alami", "0611111111"));
        members.update(new Member(id, "Sara", "Alami", "0622222222", "sara@mail.com",
                LocalDate.of(2000, 1, 2), "F", LocalDate.of(2026, 12, 1), "note"));

        MemberOverview row = members.findOverview().get(0);
        assertEquals(new Member(id, "Sara", "Alami", "0622222222", "sara@mail.com",
                LocalDate.of(2000, 1, 2), "F", LocalDate.of(2026, 12, 1), "note"), row.member());
        assertNull(row.planName());
        assertNull(row.endDate());
        assertEquals(0, row.balanceDue());
    }

    @Test
    void lastRemindedIsStoredPerMember() throws Exception {
        int sara = members.insert(member("Sara", "Alami", "0611111111"));
        int omar = members.insert(member("Omar", "Bennani", "0622222222"));
        members.markReminded(sara, LocalDateTime.of(2026, 12, 5, 18, 30, 15, 999));

        Map<Integer, LocalDateTime> reminded = new HashMap<>();
        members.findOverview().forEach(r -> reminded.put(r.member().id(), r.lastRemindedAt()));
        assertEquals(LocalDateTime.of(2026, 12, 5, 18, 30, 15), reminded.get(sara));
        assertNull(reminded.get(omar));
    }

    @Test
    void duplicatePhoneIsRejected() throws Exception {
        members.insert(member("A", "One", "0600000000"));
        SQLException e = assertThrows(SQLException.class, () -> members.insert(member("B", "Two", "0600000000")));
        assertTrue(e.getMessage().contains("UNIQUE"), e.getMessage());
    }

    @Test
    void overviewShowsLatestSubscriptionAndTotalBalance() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        subscriptions.create(sub(id, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), 250, "CASH");
        subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 100, "CARD");

        MemberOverview row = members.findOverview().get(0);
        assertEquals("Monthly", row.planName());
        assertEquals(LocalDate.of(2026, 12, 30), row.endDate());
        assertEquals(150, row.balanceDue());
    }

    @Test
    void discountedSubscriptionOwesTheFinalPrice() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        // plan price 250, 20% off: owes 200, pays 120 now
        subscriptions.create(new Subscription(null, id, planId, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30), 200, 50), 120, "CASH");

        var sub = subscriptions.findByMember(id).get(0);
        assertEquals(200, sub.price());
        assertEquals(50, sub.discount());
        assertEquals(80, sub.remaining());
        assertEquals(80, members.findOverview().get(0).balanceDue());
    }

    @Test
    void zeroFirstPaymentSavesNoPaymentRow() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 0, "CASH");
        assertEquals(0, count("payment"));
        assertEquals(250, members.findOverview().get(0).balanceDue());
    }

    @Test
    void failedPaymentRollsBackTheSubscription() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        // 'CHEQUE' breaks the payment CHECK constraint, so the subscription must not be saved either
        assertThrows(SQLException.class, () ->
                subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 50, "CHEQUE"));
        assertEquals(0, count("subscription"));
    }

    @Test
    void paymentsGoToOldestUnpaidSubscription() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        int nov = subscriptions.create(sub(id, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), 200, "CASH");
        int dec = subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 0, "CASH");

        UnpaidSubscription first = subscriptions.findOldestUnpaid(id).orElseThrow();
        assertEquals(nov, first.subscriptionId());
        assertEquals(50, first.remaining());

        payments.insert(new Payment(null, nov, 50, LocalDateTime.now(), "CASH"));
        assertEquals(dec, subscriptions.findOldestUnpaid(id).orElseThrow().subscriptionId());

        payments.insert(new Payment(null, dec, 250, LocalDateTime.now(), "CARD"));
        assertTrue(subscriptions.findOldestUnpaid(id).isEmpty());
        assertEquals(0, members.findOverview().get(0).balanceDue());
    }

    @Test
    void historyListsSubscriptionsAndPaymentsNewestFirst() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        int other = members.insert(member("Sara", "Alami", "0644444444"));
        subscriptions.create(sub(id, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)), 250, "CASH");
        int dec = subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 100, "CARD");
        payments.insert(new Payment(null, dec, 50, LocalDateTime.of(2027, 1, 1, 9, 0), "CASH"));
        subscriptions.create(sub(other, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 250, "CASH");

        var subs = subscriptions.findByMember(id);
        assertEquals(2, subs.size());
        assertEquals(dec, subs.get(0).id());
        assertEquals(150, subs.get(0).paid());
        assertEquals(100, subs.get(0).remaining());
        assertEquals(0, subs.get(1).remaining());

        var pays = payments.findByMember(id);
        assertEquals(3, pays.size()); // the other member's payment is not included
        assertEquals(50, pays.get(0).amount());
        assertEquals("Omar Bennani", pays.get(0).memberName());
        assertEquals("Monthly", pays.get(0).planName());
    }

    @Test
    void receiptTotalsAreAsOfEachPayment() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        int s = subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 100, "CASH");
        payments.insert(new Payment(null, s, 50, LocalDateTime.now().plusMinutes(1), "CARD"));

        var list = payments.findByMember(id); // newest first
        assertEquals(150, list.get(0).paidToDate());       // second receipt: 100 + 50
        assertEquals(100, list.get(0).remainingAfter());   // 250 - 150
        assertEquals(100, list.get(1).paidToDate());       // first receipt, reprinted later: still only 100
        assertEquals(150, list.get(1).remainingAfter());
        assertEquals("0633333333", list.get(1).memberPhone());
        assertEquals(LocalDate.of(2026, 12, 30), list.get(1).endDate());
    }

    @Test
    void paymentsBetweenIncludesBothEndDays() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        int s = subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 0, "CASH");
        payments.insert(new Payment(null, s, 10, LocalDateTime.of(2026, 11, 30, 23, 59, 59), "CASH")); // day before
        payments.insert(new Payment(null, s, 20, LocalDateTime.of(2026, 12, 1, 0, 0, 0), "CASH"));
        payments.insert(new Payment(null, s, 30, LocalDateTime.of(2026, 12, 5, 23, 59, 59), "CARD"));
        payments.insert(new Payment(null, s, 40, LocalDateTime.of(2026, 12, 6, 0, 0, 0), "CASH"));     // day after

        var found = payments.findBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5));
        assertEquals(List.of(30.0, 20.0), found.stream().map(p -> p.amount()).toList()); // newest first
    }

    @Test
    void deleteCascadesToSubscriptionsPaymentsAndVisits() throws Exception {
        int id = members.insert(member("Omar", "Bennani", "0633333333"));
        subscriptions.create(sub(id, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)), 250, "CASH");
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.execute("INSERT INTO attendance(member_id, checked_in_at) VALUES (" + id + ", '2026-12-05T10:00:00')");
        }
        members.delete(id);
        assertEquals(List.of(), members.findOverview());
        assertEquals(0, count("subscription") + count("payment") + count("attendance"));
    }

    private static int count(String table) throws SQLException {
        try (Connection c = Database.connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.getInt(1);
        }
    }
}
