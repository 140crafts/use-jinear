package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import co.jinear.core.repository.note.idempotency.NoteIdempotencyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IdempotentNoteCreateServiceTest extends BaseTest {

    private static final String NOTE_ID = "note-1";
    private static final String EXISTING_NOTE_ID = "note-existing";

    @Mock
    private NoteOperationService noteOperationService;
    @Mock
    private NoteIdempotencyRepository noteIdempotencyRepository;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteLockService noteLockService;

    private IdempotentNoteCreateService idempotentNoteCreateService;

    @BeforeEach
    void setUp() {
        idempotentNoteCreateService = new IdempotentNoteCreateService(
                noteOperationService,
                noteIdempotencyRepository,
                noteRetrieveService,
                noteLockService
        );
    }

    @Test
    void should_create_note_and_store_its_id_under_the_lock_when_no_note_was_created_before() {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        when(noteIdempotencyRepository.retrieveDraftsActualNoteId(noteInitializeVo)).thenReturn(null);
        when(noteOperationService.initialize(noteInitializeVo)).thenReturn(noteDto);

        NoteDto result = idempotentNoteCreateService.initialize(noteInitializeVo);

        assertThat(result).isSameAs(noteDto);
        InOrder inOrder = Mockito.inOrder(noteLockService, noteIdempotencyRepository, noteOperationService);
        inOrder.verify(noteLockService).retryableLockForNoteInit(noteInitializeVo);
        inOrder.verify(noteIdempotencyRepository).retrieveDraftsActualNoteId(noteInitializeVo);
        inOrder.verify(noteOperationService).initialize(noteInitializeVo);
        inOrder.verify(noteIdempotencyRepository).storeDraftsActualNoteId(noteInitializeVo, NOTE_ID);
        inOrder.verify(noteLockService).unlockForNoteInit(noteInitializeVo);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(noteRetrieveService);
    }

    @Test
    void should_return_the_note_created_before_without_creating_a_second_one() {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        NoteDto existingNoteDto = new NoteDto();
        existingNoteDto.setNoteId(EXISTING_NOTE_ID);
        when(noteIdempotencyRepository.retrieveDraftsActualNoteId(noteInitializeVo)).thenReturn(EXISTING_NOTE_ID);
        when(noteRetrieveService.retrieve(EXISTING_NOTE_ID)).thenReturn(existingNoteDto);

        NoteDto result = idempotentNoteCreateService.initialize(noteInitializeVo);

        assertThat(result).isSameAs(existingNoteDto);
        verifyNoInteractions(noteOperationService);
        verify(noteIdempotencyRepository, never()).storeDraftsActualNoteId(eq(noteInitializeVo), anyString());
        verify(noteLockService).unlockForNoteInit(noteInitializeVo);
    }

    @Test
    void should_release_the_lock_when_note_creation_fails() {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        when(noteIdempotencyRepository.retrieveDraftsActualNoteId(noteInitializeVo)).thenReturn(null);
        when(noteOperationService.initialize(noteInitializeVo)).thenThrow(new NotValidException());

        assertThatThrownBy(() -> idempotentNoteCreateService.initialize(noteInitializeVo))
                .isInstanceOf(NotValidException.class);

        verify(noteIdempotencyRepository, never()).storeDraftsActualNoteId(eq(noteInitializeVo), anyString());
        verify(noteLockService).unlockForNoteInit(noteInitializeVo);
    }

    @Test
    void should_not_create_or_unlock_when_the_lock_can_not_be_taken() {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        doThrow(new LockedException(LockSourceType.NOTE_INIT, "note-init:workspace-1:account-1:conversation-1")).when(noteLockService).retryableLockForNoteInit(noteInitializeVo);

        assertThatThrownBy(() -> idempotentNoteCreateService.initialize(noteInitializeVo))
                .isInstanceOf(LockedException.class);

        verify(noteLockService, never()).unlockForNoteInit(noteInitializeVo);
        verifyNoInteractions(noteIdempotencyRepository, noteOperationService, noteRetrieveService);
    }
}
