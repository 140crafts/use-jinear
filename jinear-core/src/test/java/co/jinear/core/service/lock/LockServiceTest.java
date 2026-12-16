package co.jinear.core.service.lock;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.repository.lock.LockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LockServiceTest extends BaseTest {

    @Mock
    private LockRepository lockRepository;

    private LockService lockService;

    @BeforeEach
    void setUp() {
        lockService = new LockService(lockRepository, new RedisKeyGenerator());
    }

    @Test
    void should_acquire_the_generated_key_with_ttl_and_unit_of_the_source() {
        when(lockRepository.acquire("note:init:lock:note-1", 30, TimeUnit.SECONDS)).thenReturn(Boolean.TRUE);

        lockService.lock("note-1", LockSourceType.NOTE_INIT);

        verify(lockRepository).acquire("note:init:lock:note-1", 30, TimeUnit.SECONDS);
    }

    @Test
    void should_throw_locked_exception_when_the_key_is_locked_before() {
        when(lockRepository.acquire("note:init:lock:note-1", 30, TimeUnit.SECONDS)).thenReturn(Boolean.FALSE);

        assertThatThrownBy(() -> lockService.lock("note-1", LockSourceType.NOTE_INIT))
                .isInstanceOf(LockedException.class)
                .hasMessage("common.error.system.locked-before")
                .satisfies(exception -> {
                    LockedException lockedException = (LockedException) exception;
                    assertThat(lockedException.getKey()).isEqualTo("note-1");
                    assertThat(lockedException.getLockSourceType()).isEqualTo(LockSourceType.NOTE_INIT);
                });
    }

    @Test
    void should_throw_locked_exception_when_the_repository_answers_null() {
        when(lockRepository.acquire(anyString(), anyInt(), any(TimeUnit.class))).thenReturn(null);

        assertThatThrownBy(() -> lockService.lock("note-1", LockSourceType.NOTE_INIT))
                .isInstanceOf(LockedException.class);
    }

    @Test
    void should_throw_locked_exception_when_the_key_is_null_without_calling_the_repository() {
        assertThatThrownBy(() -> lockService.lock(null, LockSourceType.NOTE_INIT))
                .isInstanceOf(LockedException.class);

        verifyNoInteractions(lockRepository);
    }

    @Test
    void should_remove_the_generated_key_on_unlock() {
        lockService.unlock("note-1", LockSourceType.NOTE_INIT);

        verify(lockRepository).remove("note:init:lock:note-1");
    }

    @Test
    void should_do_nothing_on_unlock_when_the_key_is_null() {
        lockService.unlock(null, LockSourceType.NOTE_INIT);

        verifyNoInteractions(lockRepository);
    }

    @Test
    void should_report_a_key_as_locked_when_the_repository_says_it_exists() {
        when(lockRepository.exist("note:init:lock:note-1")).thenReturn(Boolean.TRUE);

        boolean locked = lockService.isLocked("note-1", LockSourceType.NOTE_INIT);

        assertThat(locked).isTrue();
    }

    @Test
    void should_report_a_key_as_not_locked_when_the_repository_says_it_does_not_exist() {
        when(lockRepository.exist("note:init:lock:note-1")).thenReturn(Boolean.FALSE);

        boolean locked = lockService.isLocked("note-1", LockSourceType.NOTE_INIT);

        assertThat(locked).isFalse();
    }

    @Test
    void should_report_a_null_key_as_not_locked_without_calling_the_repository() {
        boolean locked = lockService.isLocked(null, LockSourceType.NOTE_INIT);

        assertThat(locked).isFalse();

        verifyNoInteractions(lockRepository);
    }
}
