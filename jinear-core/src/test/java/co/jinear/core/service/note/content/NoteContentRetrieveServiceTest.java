package co.jinear.core.service.note.content;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteContentConverter;
import co.jinear.core.exception.note.NoteCrdtException;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.service.richtext.crdt.NoteCrdtEngine;
import co.jinear.core.service.richtext.sync.RichTextSyncOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteContentRetrieveServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final List<String> STATES = List.of("AAA=", "AQID");

    @Mock
    private RichTextSyncOperationService richTextSyncOperationService;
    @Mock
    private NoteCrdtEngine noteCrdtEngine;
    @Mock
    private NoteContentConverter noteContentConverter;

    private NoteContentRetrieveService noteContentRetrieveService;

    @BeforeEach
    void setUp() {
        noteContentRetrieveService = new NoteContentRetrieveService(
                richTextSyncOperationService,
                noteCrdtEngine,
                noteContentConverter
        );
    }

    @Test
    void should_read_crdt_document_through_the_engine() {
        NoteDto noteDto = buildNote();
        RichTextDocumentDto document = buildDocument(RichTextFormat.CRDT);
        NoteContentDto noteContentDto = new NoteContentDto();
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.read(STATES)).thenReturn(noteContentDto);

        NoteContentDto result = noteContentRetrieveService.retrieve(noteDto);

        assertThat(result).isSameAs(noteContentDto);
        verifyNoInteractions(noteContentConverter);
    }

    @Test
    void should_return_stored_projection_of_a_legacy_document_without_the_engine() {
        NoteDto noteDto = buildNote();
        RichTextDocumentDto document = buildDocument(RichTextFormat.LEGACY);
        NoteContentDto projection = new NoteContentDto();
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteContentConverter.projection(document)).thenReturn(projection);

        NoteContentDto result = noteContentRetrieveService.retrieve(noteDto);

        assertThat(result).isSameAs(projection);
        verifyNoInteractions(noteCrdtEngine);
    }

    @Test
    void should_fall_back_to_stored_projection_when_engine_can_not_read_the_document() {
        NoteDto noteDto = buildNote();
        RichTextDocumentDto document = buildDocument(RichTextFormat.CRDT);
        NoteContentDto projection = new NoteContentDto();
        when(richTextSyncOperationService.retrieveDocument(RICH_TEXT_ID)).thenReturn(document);
        when(noteCrdtEngine.read(STATES)).thenThrow(new NoteCrdtException("note.error.crdt"));
        when(noteContentConverter.projection(document)).thenReturn(projection);

        NoteContentDto result = noteContentRetrieveService.retrieve(noteDto);

        assertThat(result).isSameAs(projection);
    }

    private NoteDto buildNote() {
        NoteDto noteDto = new NoteDto();
        noteDto.setRichTextId(RICH_TEXT_ID);
        return noteDto;
    }

    private RichTextDocumentDto buildDocument(RichTextFormat format) {
        RichTextDocumentDto document = new RichTextDocumentDto();
        document.setFormat(format);
        document.setStates(STATES);
        document.setValue("<p>Stored</p>");
        return document;
    }
}
