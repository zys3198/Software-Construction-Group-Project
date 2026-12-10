package com.campus.lowcarbon.util;

import com.campus.lowcarbon.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidatorTest {

    @Test
    void usernameRules() {
        assertDoesNotThrow(() -> Validator.validateUsername("abc_123"));
        assertThrows(ValidationException.class, () -> Validator.validateUsername(null));
        assertThrows(ValidationException.class, () -> Validator.validateUsername("ab"));
        assertThrows(ValidationException.class, () -> Validator.validateUsername("a".repeat(21)));
        assertThrows(ValidationException.class, () -> Validator.validateUsername("中文用户"));
        assertThrows(ValidationException.class, () -> Validator.validateUsername("user-name"));
    }

    @Test
    void passwordRules() {
        assertDoesNotThrow(() -> Validator.validatePassword("abc123"));
        assertThrows(ValidationException.class, () -> Validator.validatePassword(null));
        assertThrows(ValidationException.class, () -> Validator.validatePassword("a1"));
        assertThrows(ValidationException.class, () -> Validator.validatePassword("a".repeat(50) + "1"));
        assertThrows(ValidationException.class, () -> Validator.validatePassword("123456"));
        assertThrows(ValidationException.class, () -> Validator.validatePassword("abcdef"));
    }

    @Test
    void titleAndDescriptionRules() {
        assertDoesNotThrow(() -> Validator.validateTitle("二手教材"));
        assertThrows(ValidationException.class, () -> Validator.validateTitle(null));
        assertThrows(ValidationException.class, () -> Validator.validateTitle("   "));
        assertThrows(ValidationException.class, () -> Validator.validateTitle("题".repeat(51)));
        assertDoesNotThrow(() -> Validator.validateDescription(null));
        assertThrows(ValidationException.class,
                () -> Validator.validateDescription("描".repeat(501)));
    }

    @Test
    void normalizeTagsTrimsDeduplicatesAndLimits() {
        assertNull(Validator.normalizeTags(null));
        assertNull(Validator.normalizeTags("  "));
        assertEquals("教材,数学", Validator.normalizeTags(" 教材， 数学,教材 "));
        assertEquals("a,b,c", Validator.normalizeTags(" a、b；c "));
        assertEquals("a,b", Validator.normalizeTags("a b"));
        assertEquals("a", Validator.normalizeTags("a,,,,"));
        assertThrows(ValidationException.class,
                () -> Validator.normalizeTags("一,二,三,四,五,六"));
        assertThrows(ValidationException.class,
                () -> Validator.normalizeTags("标".repeat(21)));
    }

    @Test
    void priceRules() {
        assertEquals(0, Validator.parsePrice(" "));
        assertEquals(12.5, Validator.parsePrice(" 12.5 "));
        assertThrows(ValidationException.class, () -> Validator.parsePrice("abc"));
        assertThrows(ValidationException.class, () -> Validator.parsePrice("-1"));
        assertThrows(ValidationException.class, () -> Validator.validatePrice(Double.NaN));
        assertThrows(ValidationException.class,
                () -> Validator.validatePrice(Double.POSITIVE_INFINITY));
        assertDoesNotThrow(() -> Validator.validatePrice(0));
    }

    @Test
    void optionalMoneyRules() {
        assertNull(Validator.parseOptionalMoney(null));
        assertNull(Validator.parseOptionalMoney("  "));
        assertEquals(8.0, Validator.parseOptionalMoney("8"));
        assertThrows(ValidationException.class, () -> Validator.parseOptionalMoney("x"));
        assertThrows(ValidationException.class, () -> Validator.parseOptionalMoney("-2"));
        assertThrows(ValidationException.class, () -> Validator.parseOptionalMoney("NaN"));
        assertThrows(ValidationException.class, () -> Validator.parseOptionalMoney("Infinity"));
    }

    @Test
    void messageRatingCommentCategoryAndCo2Rules() {
        assertDoesNotThrow(() -> Validator.validateMessage(null));
        assertThrows(ValidationException.class,
                () -> Validator.validateMessage("留".repeat(301)));
        assertDoesNotThrow(() -> Validator.validateRating(1));
        assertDoesNotThrow(() -> Validator.validateRating(5));
        assertThrows(ValidationException.class, () -> Validator.validateRating(0));
        assertThrows(ValidationException.class, () -> Validator.validateRating(6));
        assertThrows(ValidationException.class,
                () -> Validator.validateComment("评".repeat(201)));
        assertThrows(ValidationException.class, () -> Validator.validateCategoryName(" "));
        assertThrows(ValidationException.class,
                () -> Validator.validateCategoryName("类".repeat(31)));
        assertThrows(ValidationException.class, () -> Validator.validateCo2Factor(-0.1));
        assertThrows(ValidationException.class, () -> Validator.validateCo2Factor(Double.NaN));
        assertDoesNotThrow(() -> Validator.validateCo2Factor(0));
    }
}
