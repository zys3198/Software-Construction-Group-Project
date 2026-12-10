package com.campus.lowcarbon.pattern;

import com.campus.lowcarbon.TestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultCreditStrategyTest {

    private DefaultCreditStrategy strategy;

    @BeforeEach
    void setUp() {
        TestSupport.reset();
        strategy = new DefaultCreditStrategy();
    }

    @Test
    void mapsRatingBandsToDeltas() {
        assertEquals(85, strategy.adjust(80, 5.0));
        assertEquals(85, strategy.adjust(80, 4.5));
        assertEquals(82, strategy.adjust(80, 4.4));
        assertEquals(82, strategy.adjust(80, 4.0));
        assertEquals(80, strategy.adjust(80, 3.9));
        assertEquals(80, strategy.adjust(80, 3.0));
        assertEquals(77, strategy.adjust(80, 2.9));
        assertEquals(77, strategy.adjust(80, 2.0));
        assertEquals(75, strategy.adjust(80, 1.0));
    }

    @Test
    void ignoresEmptyAverageAndClampsToBounds() {
        assertEquals(80, strategy.adjust(80, 0));
        assertEquals(80, strategy.adjust(80, -1));
        assertEquals(100, strategy.adjust(98, 5.0));
        assertEquals(100, strategy.adjust(100, 5.0));
        assertEquals(0, strategy.adjust(2, 1.0));
        assertEquals(0, strategy.adjust(0, 1.0));
    }

    @Test
    void appliesCustomThresholdsAndDeltas() {
        DefaultCreditStrategy custom = new DefaultCreditStrategy(
                new DefaultCreditStrategy.Rule(0, 100, 4.8, 4.5, 3.5, 2.5, 10, 5, 1, -5, -10));
        assertEquals(90, custom.adjust(80, 4.8));
        assertEquals(85, custom.adjust(80, 4.5));
        assertEquals(81, custom.adjust(80, 3.5));
        assertEquals(75, custom.adjust(80, 2.5));
        assertEquals(70, custom.adjust(80, 2.4));
    }

    @Test
    void clampsOutOfRangeBoundsAndRejectsInconsistentConfiguration() {
        DefaultCreditStrategy clamped = new DefaultCreditStrategy(
                new DefaultCreditStrategy.Rule(-20, 120, 4.5, 4.0, 3.0, 2.0, 5, 2, 0, -3, -5));
        assertEquals(100, clamped.adjust(99, 5.0));
        assertEquals(0, clamped.adjust(1, 1.0));

        assertThrows(IllegalStateException.class,
                () -> new DefaultCreditStrategy(
                        new DefaultCreditStrategy.Rule(120, -5, 4.5, 4.0, 3.0, 2.0,
                                5, 2, 0, -3, -5)));
        assertThrows(IllegalStateException.class,
                () -> new DefaultCreditStrategy(
                        new DefaultCreditStrategy.Rule(0, 100, 4.0, 4.5, 3.0, 2.0,
                                5, 2, 0, -3, -5)));
    }
}
