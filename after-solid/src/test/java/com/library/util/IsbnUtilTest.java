package com.library.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IsbnUtilTest {

    @Test
    void normalizeRemovesHyphensAndSpaces() {
        assertEquals("9780134494166", IsbnUtil.normalize("978-0-1344-9416-6"));
        assertEquals("9780134494166", IsbnUtil.normalize(" 978 0134 494166 "));
        assertEquals("", IsbnUtil.normalize(null));
    }

    @Test
    void calculatesStandardIsbn13CheckDigit() {
        // Clean Architecture: 978-0134494166
        assertEquals(6, IsbnUtil.calculateCheckDigit("978013449416"));
        // Clean Code: 978-0132350884
        assertEquals(4, IsbnUtil.calculateCheckDigit("978013235088"));
    }

    @Test
    void validatesWellFormedIsbn13() {
        assertTrue(IsbnUtil.isValidIsbn13("978-0134494166"));
        assertTrue(IsbnUtil.isValidIsbn13("9780134494166"));
        assertNull(IsbnUtil.validateWithMessage("978-0-1344-9416-6"));
    }

    @Test
    void rejectsInvalidPrefixLengthOrCheckDigit() {
        assertFalse(IsbnUtil.isValidIsbn13("9770134494166")); // invalid prefix
        assertFalse(IsbnUtil.isValidIsbn13("978013449416"));  // too short
        assertFalse(IsbnUtil.isValidIsbn13("9780134494160")); // bad check digit
        assertFalse(IsbnUtil.isValidIsbn13("978013449416X")); // non-digit

        assertNotNull(IsbnUtil.validateWithMessage(""));
        assertNotNull(IsbnUtil.validateWithMessage("977-0134494166"));
        assertNotNull(IsbnUtil.validateWithMessage("978-0134494160"));
    }

    @Test
    void generatesValidUniqueIsbn13Candidates() {
        String first = IsbnUtil.generateIsbn13("978");
        assertTrue(IsbnUtil.isValidIsbn13(first));
        assertTrue(first.startsWith("978-"));

        String second = IsbnUtil.generateIsbn13("979");
        assertTrue(IsbnUtil.isValidIsbn13(second));
        assertTrue(second.startsWith("979-"));

        Set<String> seen = new HashSet<>();
        seen.add(first);
        String unique = IsbnUtil.generateUniqueIsbn13("978", seen::contains);
        assertTrue(IsbnUtil.isValidIsbn13(unique));
        assertFalse(seen.contains(unique));
    }
}
