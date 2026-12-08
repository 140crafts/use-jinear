package co.jinear.core.manager.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.richtext.AppendRichTextUpdateVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.richtext.RichTextAppendDto;
import co.jinear.core.model.dto.richtext.RichTextStateDto;
import co.jinear.core.model.dto.richtext.RichTextUpdatesDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.request.richtext.AppendRichTextUpdateRequest;
import co.jinear.core.model.request.richtext.SeedRichTextRequest;
import co.jinear.core.model.request.richtext.SnapshotRichTextRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.richtext.RichTextAppendResponse;
import co.jinear.core.model.response.richtext.RichTextStateResponse;
import co.jinear.core.model.response.richtext.RichTextUpdatesResponse;
import co.jinear.core.model.vo.richtext.AppendRichTextUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.service.richtext.sync.RichTextSyncAuthResolver;
import co.jinear.core.service.richtext.sync.RichTextSyncOperationService;
import co.jinear.core.service.richtext.sync.RichTextSyncService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextSyncManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String STATE = "AQID";
    private static final long SINCE = 4L;
    private static final long UP_TO_SEQ = 7L;

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private RichTextSyncAuthResolver richTextSyncAuthResolver;
    @Mock
    private RichTextSyncOperationService richTextSyncOperationService;
    @Mock
    private RichTextSyncService richTextSyncService;
    @Mock
    private AppendRichTextUpdateVoConverter appendRichTextUpdateVoConverter;

    private RichTextSyncManager richTextSyncManager;

    @BeforeEach
    void setUp() {
        richTextSyncManager = new RichTextSyncManager(
                sessionInfoService,
                richTextRetrieveService,
                richTextSyncAuthResolver,
                richTextSyncOperationService,
                richTextSyncService,
                appendRichTextUpdateVoConverter
        );
    }

    @Test
    void should_retrieve_state_after_read_access_is_validated() {
        RichText richText = buildRichText();
        RichTextStateDto richTextStateDto = new RichTextStateDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        when(richTextSyncService.retrieveState(RICH_TEXT_ID)).thenReturn(richTextStateDto);

        RichTextStateResponse response = richTextSyncManager.retrieveState(RICH_TEXT_ID);

        assertThat(response.getRichTextStateDto()).isSameAs(richTextStateDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, richTextSyncService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);
        inOrder.verify(richTextSyncService).retrieveState(RICH_TEXT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_read_state() {
        RichText richText = buildRichText();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextSyncManager.retrieveState(RICH_TEXT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(richTextSyncService);
    }

    @Test
    void should_retrieve_updates_since_the_given_seq_after_read_access_is_validated() {
        RichText richText = buildRichText();
        RichTextUpdatesDto richTextUpdatesDto = new RichTextUpdatesDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        when(richTextSyncService.getUpdates(RICH_TEXT_ID, SINCE)).thenReturn(richTextUpdatesDto);

        RichTextUpdatesResponse response = richTextSyncManager.retrieveUpdates(RICH_TEXT_ID, SINCE);

        assertThat(response.getRichTextUpdatesDto()).isSameAs(richTextUpdatesDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, richTextSyncService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);
        inOrder.verify(richTextSyncService).getUpdates(RICH_TEXT_ID, SINCE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_read_updates() {
        RichText richText = buildRichText();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextSyncManager.retrieveUpdates(RICH_TEXT_ID, SINCE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(richTextSyncService);
    }

    @Test
    void should_append_update_with_the_caller_and_session_after_write_access_is_validated() {
        RichText richText = buildRichText();
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        AppendRichTextUpdateVo appendRichTextUpdateVo = new AppendRichTextUpdateVo();
        RichTextAppendDto richTextAppendDto = new RichTextAppendDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        when(appendRichTextUpdateVoConverter.convert(request, RICH_TEXT_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(appendRichTextUpdateVo);
        when(richTextSyncOperationService.appendUpdate(appendRichTextUpdateVo)).thenReturn(richTextAppendDto);

        RichTextAppendResponse response = richTextSyncManager.appendUpdate(RICH_TEXT_ID, request);

        assertThat(response.getRichTextAppendDto()).isSameAs(richTextAppendDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, appendRichTextUpdateVoConverter, richTextSyncOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanWrite(ACCOUNT_ID, richText);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(appendRichTextUpdateVoConverter).convert(request, RICH_TEXT_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(richTextSyncOperationService).appendUpdate(appendRichTextUpdateVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_write_on_append() {
        RichText richText = buildRichText();
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanWrite(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextSyncManager.appendUpdate(RICH_TEXT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(appendRichTextUpdateVoConverter, richTextSyncOperationService);
    }

    @Test
    void should_seed_state_after_write_access_is_validated() {
        RichText richText = buildRichText();
        SeedRichTextRequest request = new SeedRichTextRequest();
        request.setState(STATE);
        RichTextStateDto richTextStateDto = new RichTextStateDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        when(richTextSyncOperationService.seed(RICH_TEXT_ID, STATE)).thenReturn(richTextStateDto);

        RichTextStateResponse response = richTextSyncManager.seed(RICH_TEXT_ID, request);

        assertThat(response.getRichTextStateDto()).isSameAs(richTextStateDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, richTextSyncOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanWrite(ACCOUNT_ID, richText);
        inOrder.verify(richTextSyncOperationService).seed(RICH_TEXT_ID, STATE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_write_on_seed() {
        RichText richText = buildRichText();
        SeedRichTextRequest request = new SeedRichTextRequest();
        request.setState(STATE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanWrite(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextSyncManager.seed(RICH_TEXT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(richTextSyncOperationService);
    }

    @Test
    void should_snapshot_state_after_write_access_is_validated() {
        RichText richText = buildRichText();
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(STATE);
        request.setUpToSeq(UP_TO_SEQ);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);

        BaseResponse response = richTextSyncManager.snapshot(RICH_TEXT_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, richTextSyncOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanWrite(ACCOUNT_ID, richText);
        inOrder.verify(richTextSyncOperationService).snapshot(RICH_TEXT_ID, STATE, UP_TO_SEQ);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_write_on_snapshot() {
        RichText richText = buildRichText();
        SnapshotRichTextRequest request = new SnapshotRichTextRequest();
        request.setState(STATE);
        request.setUpToSeq(UP_TO_SEQ);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanWrite(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextSyncManager.snapshot(RICH_TEXT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(richTextSyncOperationService);
    }

    private RichText buildRichText() {
        RichText richText = new RichText();
        richText.setRichTextId(RICH_TEXT_ID);
        return richText;
    }
}
