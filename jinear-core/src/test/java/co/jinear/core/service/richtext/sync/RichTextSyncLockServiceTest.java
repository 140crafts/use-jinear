package co.jinear.core.service.richtext.sync;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;

class RichTextSyncLockServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";

    @Mock
    private LockService lockService;

    private RichTextSyncLockService richTextSyncLockService;

    @BeforeEach
    void setUp() {
        richTextSyncLockService = new RichTextSyncLockService(lockService);
    }

    @Test
    void should_lock_rich_text_for_sync() {
        richTextSyncLockService.lock(RICH_TEXT_ID);

        verify(lockService).lock(RICH_TEXT_ID, LockSourceType.RICH_TEXT_SYNC);
    }

    @Test
    void should_unlock_rich_text_after_sync() {
        richTextSyncLockService.unlock(RICH_TEXT_ID);

        verify(lockService).unlock(RICH_TEXT_ID, LockSourceType.RICH_TEXT_SYNC);
    }
}
