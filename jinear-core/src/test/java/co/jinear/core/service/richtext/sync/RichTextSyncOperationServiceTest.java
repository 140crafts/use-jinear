package co.jinear.core.service.richtext.sync;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.exception.note.RichTextHeadMovedException;
import co.jinear.core.model.dto.richtext.RichTextAppendDto;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import co.jinear.core.model.dto.richtext.RichTextStateDto;
import co.jinear.core.model.vo.richtext.AppendRichTextUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RichTextSyncOperationServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String STATE = "AQID";
    private static final long EXPECTED_HEAD_SEQ = 4L;
    private static final long UP_TO_SEQ = 3L;

    @Mock
    private RichTextSyncLockService richTextSyncLockService;
    @Mock
    private RichTextSyncService richTextSyncService;

    private RichTextSyncOperationService richTextSyncOperationService;

    @BeforeEach
    void setUp() {
        richTextSyncOperationService = new RichTextSyncOperationService(
                richTextSyncLockService,
                richTextSyncService
        );
    }

    @Test
    void should_retrieve_document_under_the_sync_lock() {
        RichTextDocumentDto document = new RichTextDocumentDto();
        when(richTextSyncService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);

        RichTextDocumentDto result = richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID);

        assertThat(result).isSameAs(document);
        InOrder inOrder = Mockito.inOrder(richTextSyncLockService, richTextSyncService);
        inOrder.verify(richTextSyncLockService).lock(RICH_TEXT_ID);
        inOrder.verify(richTextSyncService).retrieveDocument(RICH_TEXT_ID);
        inOrder.verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_append_update_under_the_sync_lock() {
        AppendRichTextUpdateVo appendVo = buildAppendVo();
        RichTextAppendDto richTextAppendDto = new RichTextAppendDto();
        when(richTextSyncService.appendUpdate(appendVo)).thenReturn(richTextAppendDto);

        RichTextAppendDto result = richTextSyncOperationService.appendUpdate(appendVo);

        assertThat(result).isSameAs(richTextAppendDto);
        InOrder inOrder = Mockito.inOrder(richTextSyncLockService, richTextSyncService);
        inOrder.verify(richTextSyncLockService).lock(RICH_TEXT_ID);
        inOrder.verify(richTextSyncService).appendUpdate(appendVo);
        inOrder.verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_release_the_sync_lock_when_append_fails() {
        AppendRichTextUpdateVo appendVo = buildAppendVo();
        when(richTextSyncService.appendUpdate(appendVo)).thenThrow(new NotValidException());

        assertThatThrownBy(() -> richTextSyncOperationService.appendUpdate(appendVo))
                .isInstanceOf(NotValidException.class);

        verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
    }

    @Test
    void should_append_update_at_head_under_the_sync_lock() {
        AppendRichTextUpdateVo appendVo = buildAppendVo();
        RichTextAppendDto richTextAppendDto = new RichTextAppendDto();
        when(richTextSyncService.appendUpdateAtHead(appendVo, EXPECTED_HEAD_SEQ)).thenReturn(richTextAppendDto);

        RichTextAppendDto result = richTextSyncOperationService.appendUpdateAtHead(appendVo, EXPECTED_HEAD_SEQ);

        assertThat(result).isSameAs(richTextAppendDto);
        InOrder inOrder = Mockito.inOrder(richTextSyncLockService, richTextSyncService);
        inOrder.verify(richTextSyncLockService).lock(RICH_TEXT_ID);
        inOrder.verify(richTextSyncService).appendUpdateAtHead(appendVo, EXPECTED_HEAD_SEQ);
        inOrder.verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_release_the_sync_lock_when_head_moved() {
        AppendRichTextUpdateVo appendVo = buildAppendVo();
        when(richTextSyncService.appendUpdateAtHead(appendVo, EXPECTED_HEAD_SEQ)).thenThrow(new RichTextHeadMovedException());

        assertThatThrownBy(() -> richTextSyncOperationService.appendUpdateAtHead(appendVo, EXPECTED_HEAD_SEQ))
                .isInstanceOf(RichTextHeadMovedException.class);

        verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
    }

    @Test
    void should_seed_under_the_sync_lock() {
        RichTextStateDto richTextStateDto = new RichTextStateDto();
        when(richTextSyncService.seed(RICH_TEXT_ID, STATE)).thenReturn(richTextStateDto);

        RichTextStateDto result = richTextSyncOperationService.seed(RICH_TEXT_ID, STATE);

        assertThat(result).isSameAs(richTextStateDto);
        InOrder inOrder = Mockito.inOrder(richTextSyncLockService, richTextSyncService);
        inOrder.verify(richTextSyncLockService).lock(RICH_TEXT_ID);
        inOrder.verify(richTextSyncService).seed(RICH_TEXT_ID, STATE);
        inOrder.verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_snapshot_under_the_sync_lock() {
        richTextSyncOperationService.snapshot(RICH_TEXT_ID, STATE, UP_TO_SEQ);

        InOrder inOrder = Mockito.inOrder(richTextSyncLockService, richTextSyncService);
        inOrder.verify(richTextSyncLockService).lock(RICH_TEXT_ID);
        inOrder.verify(richTextSyncService).snapshot(RICH_TEXT_ID, STATE, UP_TO_SEQ);
        inOrder.verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_release_the_sync_lock_when_snapshot_fails() {
        doThrow(new NotValidException()).when(richTextSyncService).snapshot(RICH_TEXT_ID, STATE, UP_TO_SEQ);

        assertThatThrownBy(() -> richTextSyncOperationService.snapshot(RICH_TEXT_ID, STATE, UP_TO_SEQ))
                .isInstanceOf(NotValidException.class);

        verify(richTextSyncLockService).unlock(RICH_TEXT_ID);
    }

    private AppendRichTextUpdateVo buildAppendVo() {
        AppendRichTextUpdateVo appendVo = new AppendRichTextUpdateVo();
        appendVo.setRichTextId(RICH_TEXT_ID);
        return appendVo;
    }
}
