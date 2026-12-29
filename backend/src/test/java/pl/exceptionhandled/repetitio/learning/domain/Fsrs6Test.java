package pl.exceptionhandled.repetitio.learning.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Fsrs6Test {
    private static final double EPSILON = 1e-8;

    @ParameterizedTest
    @CsvSource({"1,6.4133,0.212", "2,5.112170705601056,1.2931", "3,2.118103970459016,2.3065", "4,1,8.2956"})
    void initializesEachGrade(int grade, double difficulty, double stability) {
        Fsrs6 state = Fsrs6.initial(grade);
        assertEquals(difficulty, state.difficulty(), EPSILON);
        assertEquals(stability, state.stability());
        assertEquals(0.9, state.retrievability(stability), EPSILON);
    }

    @Test
    void matchesDirectPowerEquationsFromPyFsrs634() {
        Fsrs6 state = Fsrs6.initial(3);
        assertEquals(0.9094932559773545, state.retrievability(2), EPSILON);
        state = step(state, 3, 2, 2.111214235785395, 10.964332335820698);
        state = step(state, 2, 11, 4.748284761594571, 32.20330554579487);
        state = step(state, 4, 24, 2.9786346281464255, 123.88833892092954);
        state = step(state, 1, 180, 7.677353316853098, 4.379385304341305);
        state = step(state, 1, 0, 9.221790198543896, 1.410866143716616);
        state = step(state, 2, 0, 9.468616438513527, 1.410866143716616);
        state = step(state, 3, 0, 9.454376191371852, 1.4492282769201899);
        state = step(state, 4, 0, 9.257282509894646, 2.5563829251315133);
        step(state, 3, 36500, 9.243253596681589, 23.532406216874467);
    }

    private Fsrs6 step(Fsrs6 prior, int grade, long days, double difficulty, double stability) {
        Fsrs6 result = prior.review(grade, days);
        assertEquals(difficulty, result.difficulty(), EPSILON);
        assertEquals(stability, result.stability(), EPSILON);
        assertEquals(stability, result.interval(0.9), EPSILON);
        assertEquals(0.95, result.retrievability(result.interval(0.95)), EPSILON);
        return result;
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, 1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidRetention(double retention) {
        assertThrows(IllegalArgumentException.class, () -> Fsrs6.initial(1).interval(retention));
    }

    @Test
    void protectsStateAndTimeBoundaries() {
        Fsrs6 state = new Fsrs6(10, 0.001);
        assertEquals(0.001, state.review(1, 0).stability());
        assertEquals(0.001, state.review(1, 1).stability());
        assertThrows(IllegalArgumentException.class, () -> state.review(3, -1));
        assertThrows(IllegalArgumentException.class, () -> Fsrs6.initial(0));
        assertThrows(IllegalArgumentException.class, () -> state.review(5, 1));
        assertThrows(IllegalArgumentException.class, () -> new Fsrs6(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> new Fsrs6(10, Double.POSITIVE_INFINITY));
        assertThrows(ArithmeticException.class, () -> state.interval(Double.MIN_VALUE));
    }
}
