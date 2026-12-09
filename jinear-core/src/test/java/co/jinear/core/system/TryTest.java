package co.jinear.core.system;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TryTest extends BaseTest {

    @Test
    void should_succeed_with_the_supplied_value() {
        Supplier<String> supplier = () -> "value";

        Try<String> result = Try.of(supplier);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.isFailure()).isFalse();
        assertThat(result.get()).isEqualTo("value");
        assertThatCode(result::throwIfFailed).doesNotThrowAnyException();
    }

    @Test
    void should_fail_when_the_supplier_throws() {
        Try<String> result = failedTry();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getThrownMessage()).isInstanceOf(RuntimeException.class).hasRootCauseMessage("boom");
        assertThatThrownBy(result::get).isInstanceOf(RuntimeException.class).hasRootCauseInstanceOf(IllegalStateException.class);
        assertThatThrownBy(result::throwIfFailed).isInstanceOf(RuntimeException.class).hasRootCauseMessage("boom");
    }

    @Test
    void should_run_a_runnable_and_succeed() {
        AtomicInteger counter = new AtomicInteger();
        Runnable runnable = counter::incrementAndGet;

        Try<?> result = Try.of(runnable);

        assertThat(counter.get()).isEqualTo(1);
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void should_fail_when_the_runnable_throws() {
        Runnable failing = () -> {
            throw new IllegalArgumentException("bad");
        };

        Try<?> result = Try.of(failing);

        assertThat(result.isFailure()).isTrue();
    }

    @Test
    void should_refuse_a_null_supplier() {
        Supplier<String> supplier = null;

        assertThatThrownBy(() -> Try.of(supplier)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void should_map_a_successful_value() {
        Supplier<String> supplier = () -> "abc";

        Try<Integer> result = Try.of(supplier).map(String::length);

        assertThat(result.get()).isEqualTo(3);
    }

    @Test
    void should_turn_an_exception_of_the_map_function_into_a_failure() {
        Supplier<String> supplier = () -> "abc";

        Try<Integer> result = Try.of(supplier).map(Integer::parseInt);

        assertThat(result.isFailure()).isTrue();
    }

    @Test
    void should_not_call_the_map_function_of_a_failure() {
        AtomicInteger calls = new AtomicInteger();

        Try<Integer> result = failedTry().map(value -> calls.incrementAndGet());

        assertThat(result.isFailure()).isTrue();
        assertThat(calls.get()).isZero();
    }

    @Test
    void should_flat_map_a_successful_value() {
        Supplier<String> supplier = () -> "abc";
        Supplier<Integer> lengthSupplier = () -> 3;

        Try<Integer> result = Try.of(supplier).flatMap(value -> Try.of(lengthSupplier));

        assertThat(result.get()).isEqualTo(3);
    }

    @Test
    void should_turn_an_exception_of_the_flat_map_function_into_a_failure() {
        Supplier<String> supplier = () -> "abc";

        Try<Integer> result = Try.of(supplier).flatMap(value -> {
            throw new IllegalStateException("boom");
        });

        assertThat(result.isFailure()).isTrue();
    }

    @Test
    void should_not_call_the_flat_map_function_of_a_failure() {
        AtomicInteger calls = new AtomicInteger();
        Supplier<Integer> oneSupplier = () -> 1;

        Try<Integer> result = failedTry().flatMap(value -> {
            calls.incrementAndGet();
            return Try.of(oneSupplier);
        });

        assertThat(result.isFailure()).isTrue();
        assertThat(calls.get()).isZero();
    }

    @Test
    void should_not_expose_an_exception_for_a_success() {
        Supplier<String> supplier = () -> "value";
        Try<String> result = Try.of(supplier);

        assertThatThrownBy(result::getThrownMessage).isInstanceOf(IllegalStateException.class);
    }

    private Try<String> failedTry() {
        Supplier<String> failing = () -> {
            throw new IllegalStateException("boom");
        };
        return Try.of(failing);
    }
}
