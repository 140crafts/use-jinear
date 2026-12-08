package co.jinear.core.service.richtext.sync;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteRichTextSyncAuthStrategyTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String NOTE_ID = "note-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private WorkspaceValidator workspaceValidator;

    private NoteRichTextSyncAuthStrategy noteRichTextSyncAuthStrategy;

    @BeforeEach
    void setUp() {
        noteRichTextSyncAuthStrategy = new NoteRichTextSyncAuthStrategy(
                noteRetrieveService,
                notebookRetrieveService,
                notebookAccessValidator,
                workspaceValidator
        );
    }

    @Test
    void should_support_note_rich_texts() {
        RichTextType supported = noteRichTextSyncAuthStrategy.supports();

        assertThat(supported).isEqualTo(RichTextType.NOTE);
    }

    @Test
    void should_allow_reading_a_note_body_with_workspace_and_notebook_access() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        NotebookDto notebookDto = new NotebookDto();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        noteRichTextSyncAuthStrategy.validateCanRead(ACCOUNT_ID, richText);

        InOrder inOrder = Mockito.inOrder(noteRetrieveService, workspaceValidator, notebookRetrieveService, notebookAccessValidator);
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_allow_writing_a_note_body_with_workspace_and_notebook_access() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        NotebookDto notebookDto = new NotebookDto();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        noteRichTextSyncAuthStrategy.validateCanWrite(ACCOUNT_ID, richText);

        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
    }

    @Test
    void should_check_only_workspace_access_for_a_draft_body() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote(null);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);

        noteRichTextSyncAuthStrategy.validateCanWrite(ACCOUNT_ID, richText);

        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteRichTextSyncAuthStrategy.validateCanRead(ACCOUNT_ID, richText))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access() {
        RichText richText = buildRichText();
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        NotebookDto notebookDto = new NotebookDto();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteRichTextSyncAuthStrategy.validateCanWrite(ACCOUNT_ID, richText))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_note_of_the_body_does_not_exist() {
        RichText richText = buildRichText();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> noteRichTextSyncAuthStrategy.validateCanRead(ACCOUNT_ID, richText))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceValidator);
    }

    private RichText buildRichText() {
        RichText richText = new RichText();
        richText.setRichTextId("rich-text-1");
        richText.setRelatedObjectId(NOTE_ID);
        richText.setType(RichTextType.NOTE);
        return richText;
    }

    private NoteDto buildNote(String notebookId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        noteDto.setNotebookId(notebookId);
        return noteDto;
    }
}
