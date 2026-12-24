package co.jinear.core.service.richtext.sync;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.richtext.RichTextDocumentConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.exception.note.RichTextHeadMovedException;
import co.jinear.core.model.dto.richtext.RichTextAppendDto;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import co.jinear.core.model.dto.richtext.RichTextStateDto;
import co.jinear.core.model.dto.richtext.RichTextUpdatesDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.entity.richtext.RichTextUpdate;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.vo.mention.NoteTextChangeVo;
import co.jinear.core.model.vo.richtext.AppendRichTextUpdateVo;
import co.jinear.core.model.vo.richtext.RecordRichTextVersionVo;
import co.jinear.core.repository.RichTextRepository;
import co.jinear.core.repository.richtext.RichTextUpdateRepository;
import co.jinear.core.service.mention.NoteMentionTrackService;
import co.jinear.core.service.note.NoteFtsRefreshService;
import co.jinear.core.service.richtext.HtmlSanitizeService;
import co.jinear.core.service.richtext.version.RichTextVersionOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextSyncServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final byte[] STATE_BYTES = {0, 0};
    private static final String STATE_BASE64 = "AAA=";
    private static final byte[] UPDATE_BYTES = {1, 2, 3};
    private static final String UPDATE_BASE64 = "AQID";
    private static final String RAW_HTML = "<p>Hello</p><script>alert(1)</script>";
    private static final String SANITIZED_HTML = "<p>Hello</p>";

    @Mock
    private RichTextRepository richTextRepository;
    @Mock
    private RichTextUpdateRepository richTextUpdateRepository;
    @Mock
    private HtmlSanitizeService htmlSanitizeService;
    @Mock
    private RichTextDocumentConverter richTextDocumentConverter;
    @Mock
    private NoteFtsRefreshService noteFtsRefreshService;
    @Mock
    private RichTextVersionOperationService richTextVersionOperationService;
    @Mock
    private NoteMentionTrackService noteMentionTrackService;

    private RichTextSyncService richTextSyncService;

    @BeforeEach
    void setUp() {
        richTextSyncService = new RichTextSyncService(
                richTextRepository,
                richTextUpdateRepository,
                htmlSanitizeService,
                richTextDocumentConverter,
                noteFtsRefreshService,
                richTextVersionOperationService,
                noteMentionTrackService
        );
    }

    @Test
    void should_build_document_from_snapshot_and_updates_after_the_snapshot() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 3L, 5L);
        RichTextUpdate richTextUpdate = buildUpdate(4L);
        List<RichTextUpdate> updates = List.of(richTextUpdate);
        RichTextDocumentDto document = new RichTextDocumentDto();
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));
        when(richTextUpdateRepository.findByRichTextIdAndSeqGreaterThanOrderBySeqAsc(RICH_TEXT_ID, 3L)).thenReturn(updates);
        when(richTextDocumentConverter.convert(richText, updates)).thenReturn(document);

        RichTextDocumentDto result = richTextSyncService.retrieveDocument(RICH_TEXT_ID);

        assertThat(result).isSameAs(document);
    }

    @Test
    void should_throw_exception_when_rich_text_does_not_exist() {
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> richTextSyncService.retrieveDocument(RICH_TEXT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(richTextUpdateRepository, richTextDocumentConverter);
    }

    @Test
    void should_retrieve_state_with_encoded_snapshot_and_head_seq() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 2L, 7L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichTextStateDto result = richTextSyncService.retrieveState(RICH_TEXT_ID);

        assertThat(result.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(result.getYjsState()).isEqualTo(STATE_BASE64);
        assertThat(result.getYjsStateSeq()).isEqualTo(2L);
        assertThat(result.getHeadSeq()).isEqualTo(7L);
    }

    @Test
    void should_retrieve_state_without_snapshot_for_legacy_rich_text() {
        RichText richText = buildRichText(RichTextFormat.LEGACY, 0L, 0L);
        richText.setYjsState(null);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichTextStateDto result = richTextSyncService.retrieveState(RICH_TEXT_ID);

        assertThat(result.getFormat()).isEqualTo(RichTextFormat.LEGACY);
        assertThat(result.getYjsState()).isNull();
        assertThat(result.getHeadSeq()).isZero();
    }

    @Test
    void should_retrieve_encoded_updates_after_the_given_seq_with_head_seq() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 5L, 3L);
        RichTextUpdate richTextUpdate = buildUpdate(2L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));
        when(richTextUpdateRepository.findByRichTextIdAndSeqGreaterThanOrderBySeqAsc(RICH_TEXT_ID, 1L)).thenReturn(List.of(richTextUpdate));

        RichTextUpdatesDto result = richTextSyncService.getUpdates(RICH_TEXT_ID, 1L);

        assertThat(result.getUpdates()).containsExactly(UPDATE_BASE64);
        assertThat(result.getHeadSeq()).isEqualTo(5L);
    }

    @Test
    void should_append_update_with_next_seq_store_sanitized_projection_and_record_a_version() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 0L, 4L);
        richText.setType(RichTextType.NOTE);
        richText.setRelatedObjectId("note-1");
        richText.setValue("<p>Before</p>");
        AppendRichTextUpdateVo appendVo = buildAppendVo(RAW_HTML);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));
        when(htmlSanitizeService.sanitizeHTML(RAW_HTML)).thenReturn(SANITIZED_HTML);

        RichTextAppendDto result = richTextSyncService.appendUpdate(appendVo);

        assertThat(result.getSeq()).isEqualTo(5L);
        assertThat(richText.getUpdateSeq()).isEqualTo(5L);
        assertThat(richText.getValue()).isEqualTo(SANITIZED_HTML);
        verify(richTextRepository).save(richText);
        verify(noteFtsRefreshService).markDirty();
        ArgumentCaptor<RichTextUpdate> richTextUpdateCaptor = ArgumentCaptor.forClass(RichTextUpdate.class);
        verify(richTextUpdateRepository).save(richTextUpdateCaptor.capture());
        RichTextUpdate savedUpdate = richTextUpdateCaptor.getValue();
        assertThat(savedUpdate.getRichTextId()).isEqualTo(RICH_TEXT_ID);
        assertThat(savedUpdate.getSeq()).isEqualTo(5L);
        assertThat(savedUpdate.getUpdateBytes()).isEqualTo(UPDATE_BYTES);
        ArgumentCaptor<RecordRichTextVersionVo> recordVoCaptor = ArgumentCaptor.forClass(RecordRichTextVersionVo.class);
        verify(richTextVersionOperationService).record(recordVoCaptor.capture());
        RecordRichTextVersionVo recordVo = recordVoCaptor.getValue();
        assertThat(recordVo.getRichTextId()).isEqualTo(RICH_TEXT_ID);
        assertThat(recordVo.getType()).isEqualTo(RichTextType.NOTE);
        assertThat(recordVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(recordVo.getSessionInfoId()).isEqualTo(SESSION_ID);
        assertThat(recordVo.getHtml()).isEqualTo(SANITIZED_HTML);
        assertThat(recordVo.getTitle()).isEqualTo("Roadmap");
        ArgumentCaptor<NoteTextChangeVo> noteTextChangeVoCaptor = ArgumentCaptor.forClass(NoteTextChangeVo.class);
        verify(noteMentionTrackService).saveChangedMentionsAsPending(noteTextChangeVoCaptor.capture());
        NoteTextChangeVo noteTextChangeVo = noteTextChangeVoCaptor.getValue();
        assertThat(noteTextChangeVo.getNoteId()).isEqualTo("note-1");
        assertThat(noteTextChangeVo.getHtmlBefore()).isEqualTo("<p>Before</p>");
        assertThat(noteTextChangeVo.getHtmlAfter()).isEqualTo(SANITIZED_HTML);
        assertThat(noteTextChangeVo.getChangedByAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(noteTextChangeVo.getChangedBySessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_append_update_without_touching_projection_when_html_is_not_given() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 0L, 4L);
        richText.setValue("<p>Stored</p>");
        AppendRichTextUpdateVo appendVo = buildAppendVo(null);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichTextAppendDto result = richTextSyncService.appendUpdate(appendVo);

        assertThat(result.getSeq()).isEqualTo(5L);
        assertThat(richText.getValue()).isEqualTo("<p>Stored</p>");
        verify(richTextUpdateRepository).save(any(RichTextUpdate.class));
        verifyNoInteractions(htmlSanitizeService, noteFtsRefreshService, richTextVersionOperationService, noteMentionTrackService);
    }

    @Test
    void should_record_a_version_without_marking_note_search_dirty_for_other_rich_text_types() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 0L, 0L);
        richText.setType(RichTextType.TASK_DETAIL);
        AppendRichTextUpdateVo appendVo = buildAppendVo(RAW_HTML);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));
        when(htmlSanitizeService.sanitizeHTML(RAW_HTML)).thenReturn(SANITIZED_HTML);

        richTextSyncService.appendUpdate(appendVo);

        verify(richTextVersionOperationService).record(any(RecordRichTextVersionVo.class));
        verifyNoInteractions(noteFtsRefreshService, noteMentionTrackService);
    }

    @Test
    void should_throw_exception_when_appending_to_legacy_rich_text() {
        RichText richText = buildRichText(RichTextFormat.LEGACY, 0L, 0L);
        AppendRichTextUpdateVo appendVo = buildAppendVo(RAW_HTML);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        assertThatThrownBy(() -> richTextSyncService.appendUpdate(appendVo))
                .isInstanceOf(NotValidException.class);

        verify(richTextRepository, never()).save(any(RichText.class));
        verifyNoInteractions(richTextUpdateRepository, richTextVersionOperationService);
    }

    @Test
    void should_append_at_head_when_head_did_not_move() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 2L, 4L);
        AppendRichTextUpdateVo appendVo = buildAppendVo(null);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichTextAppendDto result = richTextSyncService.appendUpdateAtHead(appendVo, 4L);

        assertThat(result.getSeq()).isEqualTo(5L);
        verify(richTextUpdateRepository).save(any(RichTextUpdate.class));
    }

    @Test
    void should_throw_exception_when_head_moved_since_the_read() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 2L, 5L);
        AppendRichTextUpdateVo appendVo = buildAppendVo(null);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        assertThatThrownBy(() -> richTextSyncService.appendUpdateAtHead(appendVo, 4L))
                .isInstanceOf(RichTextHeadMovedException.class);

        verify(richTextRepository, never()).save(any(RichText.class));
        verifyNoInteractions(richTextUpdateRepository);
    }

    @Test
    void should_seed_legacy_rich_text_into_crdt_format() {
        RichText richText = buildRichText(RichTextFormat.LEGACY, 0L, 0L);
        richText.setYjsState(null);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichTextStateDto result = richTextSyncService.seed(RICH_TEXT_ID, UPDATE_BASE64);

        assertThat(richText.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(richText.getYjsState()).isEqualTo(UPDATE_BYTES);
        assertThat(richText.getYjsStateSeq()).isZero();
        assertThat(result.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(result.getYjsState()).isEqualTo(UPDATE_BASE64);
        verify(richTextRepository).save(richText);
    }

    @Test
    void should_return_existing_state_without_saving_when_rich_text_is_already_crdt() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 1L, 3L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichTextStateDto result = richTextSyncService.seed(RICH_TEXT_ID, UPDATE_BASE64);

        assertThat(result.getYjsState()).isEqualTo(STATE_BASE64);
        assertThat(result.getHeadSeq()).isEqualTo(3L);
        verify(richTextRepository, never()).save(any(RichText.class));
    }

    @Test
    void should_store_snapshot_and_delete_compacted_updates() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 1L, 6L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        richTextSyncService.snapshot(RICH_TEXT_ID, UPDATE_BASE64, 4L);

        assertThat(richText.getYjsState()).isEqualTo(UPDATE_BYTES);
        assertThat(richText.getYjsStateSeq()).isEqualTo(4L);
        verify(richTextRepository).save(richText);
        verify(richTextUpdateRepository).deleteByRichTextIdAndSeqLessThanEqual(RICH_TEXT_ID, 4L);
    }

    @Test
    void should_clamp_snapshot_to_the_head_seq() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 1L, 6L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        richTextSyncService.snapshot(RICH_TEXT_ID, UPDATE_BASE64, 99L);

        assertThat(richText.getYjsStateSeq()).isEqualTo(6L);
        verify(richTextUpdateRepository).deleteByRichTextIdAndSeqLessThanEqual(RICH_TEXT_ID, 6L);
    }

    @Test
    void should_skip_stale_snapshot() {
        RichText richText = buildRichText(RichTextFormat.CRDT, 4L, 6L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        richTextSyncService.snapshot(RICH_TEXT_ID, UPDATE_BASE64, 4L);

        assertThat(richText.getYjsState()).isEqualTo(STATE_BYTES);
        assertThat(richText.getYjsStateSeq()).isEqualTo(4L);
        verify(richTextRepository, never()).save(any(RichText.class));
        verify(richTextUpdateRepository, never()).deleteByRichTextIdAndSeqLessThanEqual(anyString(), anyLong());
    }

    @Test
    void should_throw_exception_when_snapshotting_legacy_rich_text() {
        RichText richText = buildRichText(RichTextFormat.LEGACY, 0L, 0L);
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        assertThatThrownBy(() -> richTextSyncService.snapshot(RICH_TEXT_ID, UPDATE_BASE64, 1L))
                .isInstanceOf(NotValidException.class);

        verify(richTextRepository, never()).save(any(RichText.class));
        verifyNoInteractions(richTextUpdateRepository);
    }

    private RichText buildRichText(RichTextFormat format, long yjsStateSeq, long updateSeq) {
        RichText richText = new RichText();
        richText.setRichTextId(RICH_TEXT_ID);
        richText.setFormat(format);
        richText.setYjsState(STATE_BYTES);
        richText.setYjsStateSeq(yjsStateSeq);
        richText.setUpdateSeq(updateSeq);
        return richText;
    }

    private RichTextUpdate buildUpdate(long seq) {
        RichTextUpdate richTextUpdate = new RichTextUpdate();
        richTextUpdate.setRichTextId(RICH_TEXT_ID);
        richTextUpdate.setSeq(seq);
        richTextUpdate.setUpdateBytes(UPDATE_BYTES);
        return richTextUpdate;
    }

    private AppendRichTextUpdateVo buildAppendVo(String html) {
        AppendRichTextUpdateVo appendVo = new AppendRichTextUpdateVo();
        appendVo.setRichTextId(RICH_TEXT_ID);
        appendVo.setAccountId(ACCOUNT_ID);
        appendVo.setSessionInfoId(SESSION_ID);
        appendVo.setUpdate(UPDATE_BASE64);
        appendVo.setHtml(html);
        appendVo.setTitle("Roadmap");
        return appendVo;
    }
}
