package co.jinear.core.validator.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteAccessValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OTHER_WORKSPACE_ID = "workspace-2";
    private static final String NOTE_OWNER_ID = "note-owner";
    private static final String VIEWER_ID = "viewer";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String OTHER_NOTEBOOK_ID = "notebook-2";
    private static final String NOTE_ID = "note-1";

    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;

    private NoteAccessValidator noteAccessValidator;

    @BeforeEach
    void setUp() {
        noteAccessValidator = new NoteAccessValidator(
                workspaceValidator,
                notebookRetrieveService,
                notebookAccessValidator
        );
    }

    @Test
    void should_allow_creating_a_draft_with_workspace_access_only() {
        noteAccessValidator.validateCanCreate(VIEWER_ID, WORKSPACE_ID, null);

        verify(workspaceValidator).validateHasAccess(VIEWER_ID, WORKSPACE_ID);
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_allow_creating_a_note_in_an_accessible_notebook_of_the_workspace() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        noteAccessValidator.validateCanCreate(VIEWER_ID, WORKSPACE_ID, NOTEBOOK_ID);

        verify(notebookAccessValidator).validateHasAccess(VIEWER_ID, notebookDto);
    }

    @Test
    void should_throw_exception_when_creating_without_workspace_access() {
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(VIEWER_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanCreate(VIEWER_ID, WORKSPACE_ID, NOTEBOOK_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookRetrieveService);
    }

    @Test
    void should_throw_exception_when_creating_in_a_notebook_of_another_workspace() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, OTHER_WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        assertThatThrownBy(() -> noteAccessValidator.validateCanCreate(VIEWER_ID, WORKSPACE_ID, NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_creating_in_a_notebook_without_access() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(VIEWER_ID, notebookDto);

        assertThatThrownBy(() -> noteAccessValidator.validateCanCreate(VIEWER_ID, WORKSPACE_ID, NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_allow_the_owner_to_edit_own_draft() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);

        noteAccessValidator.validateCanEdit(NOTE_OWNER_ID, WORKSPACE_ID, noteDto);

        verify(workspaceValidator).validateHasAccess(NOTE_OWNER_ID, WORKSPACE_ID);
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_another_member_edits_a_draft() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanEdit(VIEWER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_allow_another_member_with_notebook_access_to_edit_a_notebook_note() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        noteAccessValidator.validateCanEdit(VIEWER_ID, WORKSPACE_ID, noteDto);

        verify(notebookAccessValidator).validateHasAccess(VIEWER_ID, notebookDto);
    }

    @Test
    void should_throw_exception_when_another_member_has_no_access_to_the_notebook_of_the_note() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(VIEWER_ID, notebookDto);

        assertThatThrownBy(() -> noteAccessValidator.validateCanEdit(VIEWER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_notebook_of_the_note_is_in_another_workspace() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, OTHER_WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        assertThatThrownBy(() -> noteAccessValidator.validateCanEdit(VIEWER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_a_note_of_another_workspace_is_edited_through_this_workspace() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanEdit(NOTE_OWNER_ID, OTHER_WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_editing_without_workspace_access() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(NOTE_OWNER_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanEdit(NOTE_OWNER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_allow_the_owner_to_read_own_draft() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);

        noteAccessValidator.validateCanRead(NOTE_OWNER_ID, WORKSPACE_ID, noteDto);

        verify(workspaceValidator).validateHasAccess(NOTE_OWNER_ID, WORKSPACE_ID);
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_another_member_reads_a_draft() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanRead(VIEWER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_allow_another_member_with_notebook_access_to_read_a_notebook_note() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        noteAccessValidator.validateCanRead(VIEWER_ID, WORKSPACE_ID, noteDto);

        verify(notebookAccessValidator).validateHasAccess(VIEWER_ID, notebookDto);
    }

    @Test
    void should_throw_exception_when_another_member_reads_a_note_without_notebook_access() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(VIEWER_ID, notebookDto);

        assertThatThrownBy(() -> noteAccessValidator.validateCanRead(VIEWER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_a_note_of_another_workspace_is_read_through_this_workspace() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanRead(NOTE_OWNER_ID, OTHER_WORKSPACE_ID, noteDto))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_reading_without_workspace_access() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(NOTE_OWNER_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteAccessValidator.validateCanRead(NOTE_OWNER_ID, WORKSPACE_ID, noteDto))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_leave_out_a_note_in_a_notebook_without_access() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));
        when(notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto)).thenReturn(false);

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(noteDto));

        assertThat(readableNotes).isEmpty();
    }

    @Test
    void should_keep_a_note_in_a_notebook_with_access() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));
        when(notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto)).thenReturn(true);

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(noteDto));

        assertThat(readableNotes).containsExactly(noteDto);
    }

    @Test
    void should_keep_own_note_even_in_a_notebook_without_access() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        NoteDto noteDto = buildNote(VIEWER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));
        when(notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto)).thenReturn(false);

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(noteDto));

        assertThat(readableNotes).containsExactly(noteDto);
    }

    @Test
    void should_keep_a_draft_only_for_its_owner() {
        NoteDto someoneElsesDraft = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);
        NoteDto ownDraft = buildNote(VIEWER_ID, null, WORKSPACE_ID);

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(someoneElsesDraft, ownDraft));

        assertThat(readableNotes).containsExactly(ownDraft);
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_leave_out_a_note_of_another_workspace() {
        NoteDto noteDto = buildNote(VIEWER_ID, null, OTHER_WORKSPACE_ID);

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(noteDto));

        assertThat(readableNotes).isEmpty();
    }

    @Test
    void should_hide_notes_of_a_notebook_that_no_longer_exists() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.empty());

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(noteDto));

        assertThat(readableNotes).isEmpty();
        verifyNoInteractions(notebookAccessValidator);
    }

    @Test
    void should_hide_notes_of_a_notebook_in_another_workspace() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, OTHER_WORKSPACE_ID);
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(noteDto));

        assertThat(readableNotes).isEmpty();
        verifyNoInteractions(notebookAccessValidator);
    }

    @Test
    void should_check_each_notebook_once() {
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto otherNotebookDto = buildNotebook(OTHER_NOTEBOOK_ID, WORKSPACE_ID);
        NoteDto firstNoteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NoteDto secondNoteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NoteDto thirdNoteDto = buildNote(NOTE_OWNER_ID, OTHER_NOTEBOOK_ID, WORKSPACE_ID);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));
        when(notebookRetrieveService.retrieveOptional(OTHER_NOTEBOOK_ID)).thenReturn(Optional.of(otherNotebookDto));
        when(notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto)).thenReturn(true);
        when(notebookAccessValidator.hasAccess(VIEWER_ID, otherNotebookDto)).thenReturn(false);

        List<NoteDto> readableNotes = noteAccessValidator.filterReadable(VIEWER_ID, WORKSPACE_ID, List.of(firstNoteDto, secondNoteDto, thirdNoteDto));

        assertThat(readableNotes).containsExactly(firstNoteDto, secondNoteDto);
        verify(notebookRetrieveService, times(1)).retrieveOptional(NOTEBOOK_ID);
        verify(notebookRetrieveService, times(1)).retrieveOptional(OTHER_NOTEBOOK_ID);
    }

    @Test
    void should_have_note_access_as_a_workspace_member_who_can_read_the_notebook() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(workspaceValidator.isAccountWorkspaceMember(VIEWER_ID, WORKSPACE_ID)).thenReturn(true);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));
        when(notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto)).thenReturn(true);

        boolean hasNoteAccess = noteAccessValidator.hasNoteAccess(VIEWER_ID, noteDto);

        assertThat(hasNoteAccess).isTrue();
    }

    @Test
    void should_have_no_note_access_without_notebook_access() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(workspaceValidator.isAccountWorkspaceMember(VIEWER_ID, WORKSPACE_ID)).thenReturn(true);
        when(notebookRetrieveService.retrieveOptional(NOTEBOOK_ID)).thenReturn(Optional.of(notebookDto));
        when(notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto)).thenReturn(false);

        boolean hasNoteAccess = noteAccessValidator.hasNoteAccess(VIEWER_ID, noteDto);

        assertThat(hasNoteAccess).isFalse();
    }

    @Test
    void should_have_no_note_access_after_leaving_the_workspace_even_as_the_note_owner() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, NOTEBOOK_ID, WORKSPACE_ID);
        when(workspaceValidator.isAccountWorkspaceMember(NOTE_OWNER_ID, WORKSPACE_ID)).thenReturn(false);

        boolean hasNoteAccess = noteAccessValidator.hasNoteAccess(NOTE_OWNER_ID, noteDto);

        assertThat(hasNoteAccess).isFalse();
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_have_no_note_access_to_the_draft_of_another_member() {
        NoteDto noteDto = buildNote(NOTE_OWNER_ID, null, WORKSPACE_ID);
        when(workspaceValidator.isAccountWorkspaceMember(VIEWER_ID, WORKSPACE_ID)).thenReturn(true);

        boolean hasNoteAccess = noteAccessValidator.hasNoteAccess(VIEWER_ID, noteDto);

        assertThat(hasNoteAccess).isFalse();
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    private NoteDto buildNote(String ownerId, String notebookId, String workspaceId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setOwnerId(ownerId);
        noteDto.setNotebookId(notebookId);
        noteDto.setWorkspaceId(workspaceId);
        return noteDto;
    }

    private NotebookDto buildNotebook(String notebookId, String workspaceId) {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(notebookId);
        notebookDto.setWorkspaceId(workspaceId);
        return notebookDto;
    }
}
