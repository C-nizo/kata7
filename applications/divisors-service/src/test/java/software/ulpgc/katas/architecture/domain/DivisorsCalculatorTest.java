package software.ulpgc.katas.architecture.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class DivisorsCalculatorTest {

    @Test
    void calculatesDivisorsOfOne() {
        assertArrayEquals(new int[]{1}, DivisorsCalculator.calculate(1));
    }

    @Test
    void calculatesDivisorsOfPrimeNumber() {
        assertArrayEquals(new int[]{1, 13}, DivisorsCalculator.calculate(13));
    }

    @Test
    void calculatesDivisorsOfCompositeNumber() {
        assertArrayEquals(new int[]{1, 2, 3, 4, 6, 12}, DivisorsCalculator.calculate(12));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -12})
    void rejectsNonPositiveNumbers(int number) {
        assertThrows(IllegalArgumentException.class, () -> DivisorsCalculator.calculate(number));
    }
}
