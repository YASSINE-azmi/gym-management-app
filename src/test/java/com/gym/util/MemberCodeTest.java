package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.gym.model.Member;
import com.gym.model.MemberOverview;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MemberCodeTest {

    @Test
    void formatsWithSixDigits() {
        assertEquals("M000123", MemberCode.of(123));
        assertEquals("M000001", MemberCode.of(1));
        assertEquals("M1234567", MemberCode.of(1234567)); // more than 6 digits still works
    }

    @Test
    void parsesTypedOrScannedCodes() {
        assertEquals(123, MemberCode.parse("M000123"));
        assertEquals(123, MemberCode.parse("m000123"));
        assertEquals(123, MemberCode.parse("  M000123 \n"));   // scanners add Enter / spaces
        assertEquals(1234567, MemberCode.parse(MemberCode.of(1234567)));
    }

    @Test
    void undoesUsScannerOnFrenchKeyboard() {
        assertEquals(123, MemberCode.parse("?ààà&é\""));        // M000123 typed through AZERTY
        assertEquals(4567, MemberCode.parse("?àà'(-è"));        // M004567
        assertEquals(890, MemberCode.parse(",ààà_çà"));         // lowercase m arrives as ','
    }

    @Test
    void searchFindsExactlyTheScannedMember() {
        MemberOverview m12 = new MemberOverview(member(12, "0612000000"), null, null, 0);
        MemberOverview m123 = new MemberOverview(member(123, "0699000000"), null, null, 0);

        assertTrue(m123.matches("M000123"));
        assertFalse(m12.matches("M000123"));        // a full code matches one member only
        assertTrue(m123.matches("?ààà&é\""));      // scanned through a French keyboard
        assertTrue(m12.matches("m00001"));         // part of a code still narrows the list
        assertTrue(m123.matches("0699"));          // phone search still works
    }

    private static Member member(int id, String phone) {
        return new Member(id, "Sara", "Alami", phone, null, null, null, LocalDate.of(2026, 1, 1), null);
    }

    @Test
    void rejectsAnythingElse() {
        assertNull(MemberCode.parse(null));
        assertNull(MemberCode.parse(""));
        assertNull(MemberCode.parse("Sara"));
        assertNull(MemberCode.parse("0612345678"));             // a phone number is not a code
        assertNull(MemberCode.parse("M"));
        assertNull(MemberCode.parse("M12A"));
        assertNull(MemberCode.parse("M00001"));                 // 5 digits: part of a code, not a full one
        assertNull(MemberCode.parse("X000123"));
    }
}
