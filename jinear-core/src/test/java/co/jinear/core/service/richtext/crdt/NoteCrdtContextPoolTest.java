package co.jinear.core.service.richtext.crdt;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.note.NoteCrdtException;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Source;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Queue;
import java.util.concurrent.Semaphore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoteCrdtContextPoolTest extends BaseTest {

    private static final String EMPTY_DOC_STATES = "[\"AAA=\"]";
    private static final String PROCESS_FAILED = "note.error.document.process-failed";

    private NoteCrdtContextPool noteCrdtContextPool;

    @BeforeEach
    void setUp() {
        noteCrdtContextPool = new NoteCrdtContextPool();
    }

    @AfterEach
    void tearDown() {
        noteCrdtContextPool.close();
    }

    @Test
    void should_execute_a_function_and_return_the_context_to_the_idle_queue() {
        Queue<?> idleContexts = (Queue<?>) ReflectionTestUtils.getField(noteCrdtContextPool, "idleContexts");

        String result = noteCrdtContextPool.execute("read", EMPTY_DOC_STATES);

        assertThat(result).contains("\"title\"");
        assertThat(idleContexts).hasSize(1);
    }

    @Test
    void should_fail_when_no_permit_becomes_free_and_keep_the_permit_count() {
        Semaphore permits = (Semaphore) ReflectionTestUtils.getField(noteCrdtContextPool, "permits");
        permits.drainPermits();

        assertThatThrownBy(() -> noteCrdtContextPool.execute("read", "[]"))
                .isInstanceOf(NoteCrdtException.class)
                .hasMessage(PROCESS_FAILED);

        assertThat(permits.availablePermits()).isZero();
    }

    @Test
    void should_fail_when_interrupted_while_waiting_and_keep_the_interrupt_flag() {
        Semaphore permits = (Semaphore) ReflectionTestUtils.getField(noteCrdtContextPool, "permits");
        permits.drainPermits();
        Thread.currentThread().interrupt();

        assertThatThrownBy(() -> noteCrdtContextPool.execute("read", "[]"))
                .isInstanceOf(NoteCrdtException.class)
                .hasMessage(PROCESS_FAILED);

        assertThat(Thread.interrupted()).isTrue();
        assertThat(permits.availablePermits()).isZero();
    }

    @Test
    void should_close_the_context_on_a_non_polyglot_failure_and_stay_usable() {
        Queue<?> idleContexts = (Queue<?>) ReflectionTestUtils.getField(noteCrdtContextPool, "idleContexts");
        Semaphore permits = (Semaphore) ReflectionTestUtils.getField(noteCrdtContextPool, "permits");

        assertThatThrownBy(() -> noteCrdtContextPool.execute("missingFunction", "[]"))
                .isInstanceOf(NoteCrdtException.class)
                .hasMessage(PROCESS_FAILED);

        assertThat(idleContexts).isEmpty();
        assertThat(permits.availablePermits()).isEqualTo(2);
        String result = noteCrdtContextPool.execute("read", EMPTY_DOC_STATES);
        assertThat(result).isNotBlank();
        assertThat(idleContexts).hasSize(1);
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_report_a_bundle_load_failure_and_stay_usable() {
        Queue<Context> idleContexts = (Queue<Context>) ReflectionTestUtils.getField(noteCrdtContextPool, "idleContexts");
        noteCrdtContextPool.execute("read", EMPTY_DOC_STATES);
        Context loadedContext = idleContexts.remove();
        loadedContext.close();
        Object bundle = ReflectionTestUtils.getField(noteCrdtContextPool, "bundle");
        Source brokenBundle = Source.create("js", "throw new Error('broken')");
        ReflectionTestUtils.setField(noteCrdtContextPool, "bundle", brokenBundle);

        assertThatThrownBy(() -> noteCrdtContextPool.execute("read", EMPTY_DOC_STATES))
                .isInstanceOf(NoteCrdtException.class)
                .hasMessage(PROCESS_FAILED);

        ReflectionTestUtils.setField(noteCrdtContextPool, "bundle", bundle);
        String result = noteCrdtContextPool.execute("read", EMPTY_DOC_STATES);
        assertThat(result).isNotBlank();
    }
}
