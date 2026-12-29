package pl.exceptionhandled.repetitio.learning.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Sm2Test {
    @ParameterizedTest
    @CsvSource({"0,0,250", "1,0,250", "2,0,250", "3,1,236", "4,1,250", "5,1,260"})
    void acceptsNativeQualities(int quality, int streak, int ease) {
        assertEquals(new Sm2(streak, 1, ease), Sm2.initial().review(quality, 36500));
    }

    @Test
    void appliesPreviousEaseAndRestartsAfterLapse() {
        Sm2 state = Sm2.initial().review(4, 36500).review(4, 36500);
        assertEquals(new Sm2(2, 6, 250), state);
        state = state.review(4, 36500);
        assertEquals(new Sm2(3, 15, 250), state);
        state = state.review(3, 36500);
        assertEquals(new Sm2(4, 38, 236), state);
        state = state.review(2, 36500);
        assertEquals(new Sm2(0, 1, 236), state);
        assertEquals(new Sm2(1, 1, 246), state.review(5, 36500));
    }

    @Test
    void respectsExactCeilingsFloorAndConfiguredLimit() {
        assertEquals(207, new Sm2(5, 100, 207).review(4, 36500).intervalDays());
        assertEquals(130, new Sm2(3, 9, 132).review(3, 36500).easeHundredths());
        assertEquals(36500, new Sm2(20, 36500, 100000).review(5, 36500).intervalDays());
        assertEquals(4, new Sm2(1, 1, 250).review(4, 4).intervalDays());
    }

    @Test
    void rejectsInvalidInputsAndOverflow() {
        assertThrows(IllegalArgumentException.class, () -> Sm2.initial().review(-1, 36500));
        assertThrows(IllegalArgumentException.class, () -> Sm2.initial().review(6, 36500));
        assertThrows(IllegalArgumentException.class, () -> Sm2.initial().review(3, 0));
        assertThrows(IllegalArgumentException.class, () -> new Sm2(1, 0, 250));
        assertThrows(IllegalArgumentException.class, () -> new Sm2(2, 6, 129));
        assertThrows(ArithmeticException.class, () -> new Sm2(Integer.MAX_VALUE, 36500, 250).review(4, 36500));
    }
}
