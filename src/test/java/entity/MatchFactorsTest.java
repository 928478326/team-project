package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MatchFactorsTest {
    @Test
    void scoreRespectsTheAgreedBudgetAndIsDefinedOnlyForValidInputs() {
        final MatchFactors full = new MatchFactors(1, 1, 1, 1, true);
        assertEquals(100, full.withHistory(20));
        assertEquals(20, new MatchFactors(0, 1, 0, 0, false).withHistory(0));
        assertEquals(10, new MatchFactors(0, 0, 0, 1, false).withHistory(0));
        assertEquals(10, new MatchFactors(0, 0, 0, 0, true).withHistory(0));
        assertEquals(10, new MatchFactors(0.5, 0, 0, 0, false).withHistory(0));
        assertThrows(IllegalArgumentException.class, () -> full.withHistory(21));
        assertThrows(IllegalArgumentException.class, () -> new MatchFactors(0, -1, 0, 0, false));
        assertThrows(IllegalArgumentException.class, () -> new MatchFactors(0, 0, Double.NaN, 0, false));
    }
}
