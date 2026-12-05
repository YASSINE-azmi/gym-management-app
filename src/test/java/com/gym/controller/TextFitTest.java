package com.gym.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.gym.App;
import com.gym.dao.Database;
import com.gym.dao.MemberDao;
import com.gym.dao.PlanDao;
import com.gym.dao.SubscriptionDao;
import com.gym.model.Member;
import com.gym.model.Plan;
import com.gym.model.Subscription;
import com.gym.model.PaymentDetails;
import com.gym.util.I18n;
import com.gym.util.MemberCardPrinter;
import com.gym.util.ReceiptPrinter;
import com.gym.util.Theme;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Labeled;
import javafx.scene.text.Text;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Opens every screen in English and French at the real window size and fails if JavaFX had to cut any
 * button, label, column header or tab title short with "…". French texts are longer, so this catches layouts
 * that only fit English.
 */
class TextFitTest {

    /** Main window is 1000 x 650; the sidebar takes 190, so screens get the rest. */
    private static final double SCREEN_W = 810;
    private static final double SCREEN_H = 650;

    /** Screens shown in the main window, then dialogs shown at their own preferred size. */
    private static final List<String> SCREENS = List.of("dashboard", "members", "checkin", "reminders", "plans", "payments", "expenses", "settings");
    private static final List<String> DIALOGS = List.of("member-form", "member-details", "subscribe", "payment", "plan-form", "expense-form");

    @TempDir
    static Path dir;

    @BeforeAll
    static void startFx() throws Exception {
        Database.init("jdbc:sqlite:" + dir.resolve("fit.db"));
        // a plan with a long name and an active member, so the Plans screen shows a real card
        int plan = new PlanDao().insert(new Plan(null, "Annuel premium tout inclus (12 mois)", 365, 12500.5));
        int member = new MemberDao().insert(new Member(null, "Sara", "Alami", "0611111111", null, null, null, LocalDate.now(), null));
        new SubscriptionDao().create(new Subscription(null, member, plan, LocalDate.now(), LocalDate.now().plusDays(364), 12500.5), 0, "CASH");
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // another test started JavaFX already
        }
    }

    @AfterAll
    static void reset() {
        I18n.setLanguage("en");
    }

    @Test
    void noTextIsCutOffInEitherLanguage() throws Exception {
        List<String> cut = onFxThread(() -> {
            List<String> found = new ArrayList<>();
            for (String lang : List.of("en", "fr")) {
                I18n.setLanguage(lang);
                found.addAll(check(lang, "login", 1000, 650));
                found.addAll(check(lang, "main", 1000, 650));
                for (String view : SCREENS) {
                    found.addAll(check(lang, view, SCREEN_W, SCREEN_H));
                }
                for (String view : DIALOGS) {
                    found.addAll(check(lang, view, -1, -1));
                }
            }
            return found;
        });
        assertEquals(List.of(), cut, "texts cut off with \"…\"");
    }

    /** The printed receipt is built off-screen; it must size itself so no line prints as "…". */
    @Test
    void receiptTextIsNotCutOff() throws Exception {
        PaymentDetails payment = new PaymentDetails(1234, LocalDateTime.of(2026, 12, 5, 18, 30), 2500.5, "CARD",
                "Abdelkarim Benabdellah El Idrissi", "Annuel premium tout inclus (12 mois)", 123, "+212 6 12 34 56 78",
                LocalDate.of(2026, 12, 1), LocalDate.of(2027, 11, 30), 12500.5, 7500.5);
        List<String> cut = onFxThread(() -> {
            List<String> found = new ArrayList<>();
            for (String lang : List.of("en", "fr")) {
                I18n.setLanguage(lang);
                collect(ReceiptPrinter.layoutReceipt(payment), lang + " receipt", found);
                collect(MemberCardPrinter.layoutCard(new Member(123, "Abdelkarim", "Benabdellah El Idrissi",
                        "0611111111", null, null, null, LocalDate.now(), null)), lang + " card", found);
            }
            return found;
        });
        assertEquals(List.of(), cut, "receipt texts cut off with \"…\"");
    }

    /** Loads a view, lays it out at the given size (-1 = its preferred size) and lists the cut-off texts. */
    private static List<String> check(String lang, String view, double w, double h) throws Exception {
        Parent root = App.loader(view).load();
        Scene scene = w < 0 ? new Scene(root) : new Scene(root, w, h);
        Theme.apply(scene);
        if (w < 0) {
            root.resize(root.prefWidth(-1), root.prefHeight(-1)); // a scene not in a window does not size its root itself
        }
        for (int pass = 0; pass < 2; pass++) { // some controls (tabs, combo cells) only settle on the second pass
            root.applyCss();
            root.layout();
        }
        List<String> found = new ArrayList<>();
        collect(root, lang + " " + view, found);
        return found;
    }

    private static void collect(Node node, String where, List<String> found) {
        if (!node.isVisible()) {
            return;
        }
        // table/list rows hold data (a long name in a narrow column is normal and the column can be widened);
        // only interface texts are checked: labels, buttons, column headers, tabs
        if (node instanceof Labeled labeled && !(node instanceof IndexedCell<?>)
                && labeled.getText() != null && !labeled.getText().isEmpty()) {
            for (Node child : labeled.getChildrenUnmodifiable()) {
                // the skin's Text node holds what is actually drawn; it differs when JavaFX shortened it
                // (empty = cell not filled in yet, not a cut: a cut always leaves at least "…")
                if (child instanceof Text drawn && !drawn.getText().isEmpty() && !labeled.getText().equals(drawn.getText())) {
                    found.add(where + ": \"" + labeled.getText() + "\" shown as \"" + drawn.getText() + "\" in "
                            + Math.round(labeled.getWidth()) + "x" + Math.round(labeled.getHeight()) + " px");
                }
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collect(child, where, found);
            }
        }
    }

    private interface FxTask<T> {
        T run() throws Exception;
    }

    private static <T> T onFxThread(FxTask<T> task) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(task.run());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result.get(60, TimeUnit.SECONDS);
    }
}
