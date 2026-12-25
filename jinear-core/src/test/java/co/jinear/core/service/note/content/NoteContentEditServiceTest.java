package co.jinear.core.service.note.content;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteEditResultConverter;
import co.jinear.core.exception.note.NoteEditRejectedException;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteCrdtResultDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.NoteEditResultDto;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.model.vo.note.NoteEditVo;
import co.jinear.core.model.vo.note.NoteUpdateVo;
import co.jinear.core.model.vo.note.change.WholeBodyChange;
import co.jinear.core.model.vo.richtext.AppendRichTextUpdateVo;
import co.jinear.core.service.note.NoteOperationService;
import co.jinear.core.service.richtext.crdt.NoteCrdtEngine;
import co.jinear.core.service.richtext.sync.RichTextSyncOperationService;
import co.jinear.core.validator.note.NoteEditValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteContentEditServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String NOTE_ID = "note-1";
    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final long HEAD_SEQ = 5L;
    private static final List<String> STATES = List.of("AAA=", "AQID");
    private static final String UPDATE = "AgI=";

    @Mock
    private RichTextSyncOperationService richTextSyncOperationService;
    @Mock
    private NoteCrdtEngine noteCrdtEngine;
    @Mock
    private NoteOperationService noteOperationService;
    @Mock
    private NoteEditValidator noteEditValidator;
    @Mock
    private NoteEditResultConverter noteEditResultConverter;

    private NoteContentEditService noteContentEditService;

    @BeforeEach
    void setUp() {
        noteContentEditService = new NoteContentEditService(
                richTextSyncOperationService,
                noteCrdtEngine,
                noteOperationService,
                noteEditValidator,
                noteEditResultConverter
        );
    }

    @Test
    void should_append_body_change_at_the_read_head_and_mirror_the_new_title() {
        NoteDto noteDto = buildNote("Old title");
        RichTextDocumentDto document = buildDocument();
        NoteEditVo noteEditVo = buildEditVo("New title", new WholeBodyChange("<p>New</p>"));
        NoteContentDto currentContent = new NoteContentDto();
        currentContent.setHtml("<p>Old</p>");
        NoteCrdtResultDto noteCrdtResultDto = buildCrdtResult(true, "New title");
        NoteEditResultDto noteEditResultDto = new NoteEditResultDto();
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.read(STATES)).thenReturn(currentContent);
        when(noteCrdtEngine.edit(STATES, "<p>New</p>", "New title")).thenReturn(noteCrdtResultDto);
        when(noteEditResultConverter.convert(noteDto, true)).thenReturn(noteEditResultDto);

        NoteEditResultDto result = noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo);

        assertThat(result).isSameAs(noteEditResultDto);
        ArgumentCaptor<AppendRichTextUpdateVo> appendVoCaptor = ArgumentCaptor.forClass(AppendRichTextUpdateVo.class);
        ArgumentCaptor<NoteUpdateVo> noteUpdateVoCaptor = ArgumentCaptor.forClass(NoteUpdateVo.class);
        InOrder inOrder = Mockito.inOrder(richTextSyncOperationService, noteEditValidator, noteCrdtEngine, noteOperationService, noteEditResultConverter);
        inOrder.verify(richTextSyncOperationService).retrieveDocument(RICH_TEXT_ID);
        inOrder.verify(noteEditValidator).validateEditable(document);
        inOrder.verify(noteCrdtEngine).read(STATES);
        inOrder.verify(noteCrdtEngine).edit(STATES, "<p>New</p>", "New title");
        inOrder.verify(richTextSyncOperationService).appendUpdateAtHead(appendVoCaptor.capture(), eq(HEAD_SEQ));
        inOrder.verify(noteOperationService).update(noteUpdateVoCaptor.capture());
        inOrder.verify(noteEditResultConverter).convert(noteDto, true);
        inOrder.verifyNoMoreInteractions();
        AppendRichTextUpdateVo appendVo = appendVoCaptor.getValue();
        assertThat(appendVo.getRichTextId()).isEqualTo(RICH_TEXT_ID);
        assertThat(appendVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(appendVo.getSessionInfoId()).isEqualTo(SESSION_ID);
        assertThat(appendVo.getUpdate()).isEqualTo(UPDATE);
        assertThat(appendVo.getHtml()).isEqualTo("<p>New</p>");
        assertThat(appendVo.getTitle()).isEqualTo("New title");
        NoteUpdateVo noteUpdateVo = noteUpdateVoCaptor.getValue();
        assertThat(noteUpdateVo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(noteUpdateVo.getTitle()).isEqualTo("New title");
        assertThat(noteUpdateVo.getPerformedBy()).isEqualTo(ACCOUNT_ID);
        assertThat(noteUpdateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_edit_only_the_title_without_reading_the_body_when_no_body_change_is_given() {
        NoteDto noteDto = buildNote("Old title");
        RichTextDocumentDto document = buildDocument();
        NoteEditVo noteEditVo = buildEditVo("New title", null);
        NoteCrdtResultDto noteCrdtResultDto = buildCrdtResult(true, "New title");
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.edit(STATES, null, "New title")).thenReturn(noteCrdtResultDto);

        noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo);

        verify(noteCrdtEngine, never()).read(STATES);
        verify(richTextSyncOperationService).appendUpdateAtHead(any(AppendRichTextUpdateVo.class), eq(HEAD_SEQ));
    }

    @Test
    void should_not_append_or_mirror_when_document_did_not_change() {
        NoteDto noteDto = buildNote("Old title");
        RichTextDocumentDto document = buildDocument();
        NoteEditVo noteEditVo = buildEditVo("Old title", null);
        NoteCrdtResultDto noteCrdtResultDto = buildCrdtResult(false, "Old title");
        NoteEditResultDto noteEditResultDto = new NoteEditResultDto();
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.edit(STATES, null, "Old title")).thenReturn(noteCrdtResultDto);
        when(noteEditResultConverter.convert(noteDto, false)).thenReturn(noteEditResultDto);

        NoteEditResultDto result = noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo);

        assertThat(result).isSameAs(noteEditResultDto);
        verify(richTextSyncOperationService, never()).appendUpdateAtHead(any(AppendRichTextUpdateVo.class), anyLong());
        verifyNoInteractions(noteOperationService);
    }

    @Test
    void should_not_mirror_title_when_document_title_equals_the_note_title() {
        NoteDto noteDto = buildNote("Same title");
        RichTextDocumentDto document = buildDocument();
        NoteEditVo noteEditVo = buildEditVo(null, new WholeBodyChange("<p>New</p>"));
        NoteContentDto currentContent = new NoteContentDto();
        currentContent.setHtml("<p>Old</p>");
        NoteCrdtResultDto noteCrdtResultDto = buildCrdtResult(true, "Same title");
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.read(STATES)).thenReturn(currentContent);
        when(noteCrdtEngine.edit(STATES, "<p>New</p>", null)).thenReturn(noteCrdtResultDto);

        noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo);

        verify(richTextSyncOperationService).appendUpdateAtHead(any(AppendRichTextUpdateVo.class), eq(HEAD_SEQ));
        verifyNoInteractions(noteOperationService);
    }

    @Test
    void should_not_mirror_title_when_document_title_is_blank() {
        NoteDto noteDto = buildNote("Old title");
        RichTextDocumentDto document = buildDocument();
        NoteEditVo noteEditVo = buildEditVo(null, new WholeBodyChange("<p>New</p>"));
        NoteContentDto currentContent = new NoteContentDto();
        currentContent.setHtml("<p>Old</p>");
        NoteCrdtResultDto noteCrdtResultDto = buildCrdtResult(true, " ");
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.read(STATES)).thenReturn(currentContent);
        when(noteCrdtEngine.edit(STATES, "<p>New</p>", null)).thenReturn(noteCrdtResultDto);

        noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo);

        verifyNoInteractions(noteOperationService);
    }

    @Test
    void should_throw_exception_when_document_is_not_editable() {
        NoteDto noteDto = buildNote("Old title");
        RichTextDocumentDto document = buildDocument();
        NoteEditVo noteEditVo = buildEditVo("New title", null);
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        doThrow(new NoteEditRejectedException("note.error.edit.old-format")).when(noteEditValidator).validateEditable(document);

        assertThatThrownBy(() -> noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo))
                .isInstanceOf(NoteEditRejectedException.class);

        verifyNoInteractions(noteCrdtEngine, noteOperationService, noteEditResultConverter);
    }

    private NoteDto buildNote(String title) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setRichTextId(RICH_TEXT_ID);
        noteDto.setTitle(title);
        return noteDto;
    }

    private RichTextDocumentDto buildDocument() {
        RichTextDocumentDto document = new RichTextDocumentDto();
        document.setFormat(RichTextFormat.CRDT);
        document.setHeadSeq(HEAD_SEQ);
        document.setStates(STATES);
        return document;
    }

    private NoteEditVo buildEditVo(String title, WholeBodyChange bodyChange) {
        NoteEditVo noteEditVo = new NoteEditVo();
        noteEditVo.setNoteId(NOTE_ID);
        noteEditVo.setTitle(title);
        noteEditVo.setBodyChange(bodyChange);
        return noteEditVo;
    }

    private NoteCrdtResultDto buildCrdtResult(boolean changed, String title) {
        NoteCrdtResultDto noteCrdtResultDto = new NoteCrdtResultDto();
        noteCrdtResultDto.setChanged(changed);
        noteCrdtResultDto.setUpdate(UPDATE);
        noteCrdtResultDto.setHtml("<p>New</p>");
        noteCrdtResultDto.setTitle(title);
        return noteCrdtResultDto;
    }
}
