package co.jinear.core.system;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class NumberCompareHelperTest extends BaseTest {

    @Test
    void should_compare_longs() {
        assertThat(NumberCompareHelper.isEquals(5L, 5L)).isTrue();
        assertThat(NumberCompareHelper.isEquals(5L, 6L)).isFalse();
        assertThat(NumberCompareHelper.isLessThan(4L, 5L)).isTrue();
        assertThat(NumberCompareHelper.isLessThan(5L, 5L)).isFalse();
        assertThat(NumberCompareHelper.isLessThanOrEqual(5L, 5L)).isTrue();
        assertThat(NumberCompareHelper.isLessThanOrEqual(6L, 5L)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThan(6L, 5L)).isTrue();
        assertThat(NumberCompareHelper.isGreaterThan(5L, 5L)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(5L, 5L)).isTrue();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(4L, 5L)).isFalse();
    }

    @Test
    void should_answer_false_for_every_long_comparison_when_the_value_is_null() {
        Long value = null;

        assertThat(NumberCompareHelper.isEquals(value, 5L)).isFalse();
        assertThat(NumberCompareHelper.isLessThan(value, 5L)).isFalse();
        assertThat(NumberCompareHelper.isLessThanOrEqual(value, 5L)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThan(value, 5L)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(value, 5L)).isFalse();
    }

    @Test
    void should_compare_integers() {
        assertThat(NumberCompareHelper.isEquals(5, 5)).isTrue();
        assertThat(NumberCompareHelper.isEquals(5, 6)).isFalse();
        assertThat(NumberCompareHelper.isLessThan(4, 5)).isTrue();
        assertThat(NumberCompareHelper.isLessThan(5, 5)).isFalse();
        assertThat(NumberCompareHelper.isLessThanOrEqual(5, 5)).isTrue();
        assertThat(NumberCompareHelper.isLessThanOrEqual(6, 5)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThan(6, 5)).isTrue();
        assertThat(NumberCompareHelper.isGreaterThan(5, 5)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(5, 5)).isTrue();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(4, 5)).isFalse();
    }

    @Test
    void should_answer_false_for_every_integer_comparison_when_the_value_is_null() {
        Integer value = null;

        assertThat(NumberCompareHelper.isEquals(value, 5)).isFalse();
        assertThat(NumberCompareHelper.isLessThan(value, 5)).isFalse();
        assertThat(NumberCompareHelper.isLessThanOrEqual(value, 5)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThan(value, 5)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(value, 5)).isFalse();
    }

    @Test
    void should_compare_big_decimals_by_value_and_not_by_scale() {
        BigDecimal two = new BigDecimal("2.0");

        assertThat(NumberCompareHelper.isEquals(two, new BigDecimal("2.00"))).isTrue();
        assertThat(NumberCompareHelper.isLessThan(two, new BigDecimal("2.1"))).isTrue();
        assertThat(NumberCompareHelper.isLessThan(two, new BigDecimal("2.0"))).isFalse();
        assertThat(NumberCompareHelper.isLessThanOrEqual(two, new BigDecimal("2"))).isTrue();
        assertThat(NumberCompareHelper.isGreaterThan(two, new BigDecimal("1.9"))).isTrue();
        assertThat(NumberCompareHelper.isGreaterThan(two, new BigDecimal("2"))).isFalse();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(two, new BigDecimal("2"))).isTrue();
    }

    @Test
    void should_answer_false_for_every_big_decimal_comparison_when_one_side_is_null() {
        BigDecimal one = BigDecimal.ONE;

        assertThat(NumberCompareHelper.isEquals(null, one)).isFalse();
        assertThat(NumberCompareHelper.isEquals(one, null)).isFalse();
        assertThat(NumberCompareHelper.isLessThan(null, one)).isFalse();
        assertThat(NumberCompareHelper.isLessThanOrEqual(one, null)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThan(null, one)).isFalse();
        assertThat(NumberCompareHelper.isGreaterThanOrEqual(one, null)).isFalse();
    }

    @Test
    void should_tell_positive_and_negative_values() {
        assertThat(NumberCompareHelper.isPositive(new BigDecimal("0.01"))).isTrue();
        assertThat(NumberCompareHelper.isPositive(BigDecimal.ZERO)).isFalse();
        assertThat(NumberCompareHelper.isPositive(new BigDecimal("-1"))).isFalse();
        assertThat(NumberCompareHelper.isPositive(null)).isFalse();
        assertThat(NumberCompareHelper.isNegative(new BigDecimal("-0.01"))).isTrue();
        assertThat(NumberCompareHelper.isNegative(BigDecimal.ZERO)).isFalse();
        assertThat(NumberCompareHelper.isNegative(new BigDecimal("1"))).isFalse();
        assertThat(NumberCompareHelper.isNegative(null)).isFalse();
    }
}
