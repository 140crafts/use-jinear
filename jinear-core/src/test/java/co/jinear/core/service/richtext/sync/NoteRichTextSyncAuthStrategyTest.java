package co.jinear.core.service.richtext.sync;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class NoteRichTextSyncAuthStrategyTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String NOTE_ID = "note-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteAccessValidator noteAccessValidator;

    private NoteRichTextSyncAuthStrategy noteRichTextSyncAuthStrategy;

    @BeforeEach
    void setUp() {
        noteRichTextSyncAuthStrategy = new NoteRichTextSyncAuthStrategy(noteRetrieveService, noteAccessValidator);
    }

    @Test
    void should_support_note_rich_texts() {
        RichTextType supported = noteRichTextSyncAuthStrategy.supports();

        assertThat(supported).isEqualTo(RichTextType.NOTE);
    }

    @Test
    void should_check_note_read_access_when_reading_a_note_body() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);

        noteRichTextSyncAuthStrategy.validateCanRead(ACCOUNT_ID, richText);

        verify(noteAccessValidator).validateCanRead(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        verifyNoMoreInteractions(noteAccessValidator);
    }

    @Test
    void should_check_note_edit_access_when_writing_a_note_body() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);

        noteRichTextSyncAuthStrategy.validateCanWrite(ACCOUNT_ID, richText);

        verify(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        verifyNoMoreInteractions(noteAccessValidator);
    }

    @Test
    void should_throw_exception_when_account_can_not_read_the_note() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanRead(ACCOUNT_ID, WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteRichTextSyncAuthStrategy.validateCanRead(ACCOUNT_ID, richText))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_account_can_not_edit_the_note() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteRichTextSyncAuthStrategy.validateCanWrite(ACCOUNT_ID, richText))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_note_of_the_body_does_not_exist() {
        RichText richText = buildRichText();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> noteRichTextSyncAuthStrategy.validateCanRead(ACCOUNT_ID, richText))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(noteAccessValidator);
    }

    private RichText buildRichText() {
        RichText richText = new RichText();
        richText.setRichTextId("rich-text-1");
        richText.setRelatedObjectId(NOTE_ID);
        richText.setType(RichTextType.NOTE);
        return richText;
    }

    private NoteDto buildNote() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        return noteDto;
    }
}
