package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;

class NoteLockServiceTest extends BaseTest {

    private static final String NOTE_ID = "note-1";
    private static final String NOTE_INIT_LOCK_KEY = "note-init:workspace-1:account-1:conversation-1";
    private static final String NOTE_UPDATE_LOCK_KEY = "note-update:note-1";

    @Mock
    private LockService lockService;

    private NoteLockService noteLockService;

    @BeforeEach
    void setUp() {
        noteLockService = new NoteLockService(lockService);
    }

    @Test
    void should_lock_note_init_by_workspace_owner_and_conversation() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo();

        noteLockService.retryableLockForNoteInit(noteInitializeVo);

        verify(lockService).lock(NOTE_INIT_LOCK_KEY, LockSourceType.NOTE_INIT);
    }

    @Test
    void should_unlock_note_init_by_workspace_owner_and_conversation() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo();

        noteLockService.unlockForNoteInit(noteInitializeVo);

        verify(lockService).unlock(NOTE_INIT_LOCK_KEY, LockSourceType.NOTE_INIT);
    }

    @Test
    void should_lock_note_for_update() {
        noteLockService.lockForUpdate(NOTE_ID);

        verify(lockService).lock(NOTE_UPDATE_LOCK_KEY, LockSourceType.NOTE_UPDATE);
    }

    @Test
    void should_unlock_note_after_update() {
        noteLockService.unLockForUpdate(NOTE_ID);

        verify(lockService).unlock(NOTE_UPDATE_LOCK_KEY, LockSourceType.NOTE_UPDATE);
    }

    private NoteInitializeVo buildInitializeVo() {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        noteInitializeVo.setWorkspaceId("workspace-1");
        noteInitializeVo.setOwnerId("account-1");
        noteInitializeVo.setConversationId("conversation-1");
        return noteInitializeVo;
    }
}
