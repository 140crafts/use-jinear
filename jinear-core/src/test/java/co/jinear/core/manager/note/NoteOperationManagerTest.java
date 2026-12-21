package co.jinear.core.manager.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteInitializeRequestToVoConverter;
import co.jinear.core.converter.note.NoteUpdateRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.request.note.NoteInitializeRequest;
import co.jinear.core.model.request.note.NoteMoveRequest;
import co.jinear.core.model.request.note.NoteUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.note.NoteInitializeResponse;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import co.jinear.core.model.vo.note.NoteUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.IdempotentNoteCreateService;
import co.jinear.core.service.note.NoteOperationService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteOperationManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OTHER_WORKSPACE_ID = "workspace-2";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String TARGET_NOTEBOOK_ID = "notebook-2";
    private static final String NOTE_ID = "note-1";
    private static final String PARENT_NOTE_ID = "note-parent";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private NoteAccessValidator noteAccessValidator;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteOperationService noteOperationService;
    @Mock
    private IdempotentNoteCreateService idempotentNoteCreateService;
    @Mock
    private NoteInitializeRequestToVoConverter noteInitializeRequestToVoConverter;
    @Mock
    private NoteUpdateRequestToVoConverter noteUpdateRequestToVoConverter;
    @Mock
    private PassiveService passiveService;

    private NoteOperationManager noteOperationManager;

    @BeforeEach
    void setUp() {
        noteOperationManager = new NoteOperationManager(
                sessionInfoService,
                workspaceValidator,
                notebookAccessValidator,
                noteAccessValidator,
                notebookRetrieveService,
                noteRetrieveService,
                noteOperationService,
                idempotentNoteCreateService,
                noteInitializeRequestToVoConverter,
                noteUpdateRequestToVoConverter,
                passiveService
        );
    }

    @Test
    void should_initialize_note_in_notebook_after_workspace_and_notebook_access_are_validated() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteInitializeRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(noteInitializeVo);
        when(idempotentNoteCreateService.initialize(noteInitializeVo)).thenReturn(noteDto);

        NoteInitializeResponse response = noteOperationManager.initialize(WORKSPACE_ID, request);

        assertThat(response.getNoteDto()).isSameAs(noteDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, notebookRetrieveService, notebookAccessValidator, noteInitializeRequestToVoConverter, idempotentNoteCreateService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteInitializeRequestToVoConverter).convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(idempotentNoteCreateService).initialize(noteInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_initialize_draft_without_notebook_access_check_when_notebook_is_not_given() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        NoteDto noteDto = buildNote(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteInitializeRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(noteInitializeVo);
        when(idempotentNoteCreateService.initialize(noteInitializeVo)).thenReturn(noteDto);

        NoteInitializeResponse response = noteOperationManager.initialize(WORKSPACE_ID, request);

        assertThat(response.getNoteDto()).isSameAs(noteDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_initialize() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setNotebookId(NOTEBOOK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteOperationManager.initialize(WORKSPACE_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookRetrieveService, noteInitializeRequestToVoConverter, idempotentNoteCreateService);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_initialize() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook(NOTEBOOK_ID, WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteOperationManager.initialize(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteInitializeRequestToVoConverter, idempotentNoteCreateService);
    }

    @Test
    void should_change_notebook_after_note_edit_and_target_notebook_access_are_validated() {
        NoteDto noteDto = buildNote(null);
        NotebookDto targetNotebookDto = buildNotebook(TARGET_NOTEBOOK_ID, WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(TARGET_NOTEBOOK_ID)).thenReturn(targetNotebookDto);

        BaseResponse response = noteOperationManager.changeNotebook(WORKSPACE_ID, NOTE_ID, TARGET_NOTEBOOK_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, noteAccessValidator, notebookRetrieveService, notebookAccessValidator, noteOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        inOrder.verify(notebookRetrieveService).retrieve(TARGET_NOTEBOOK_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, targetNotebookDto);
        inOrder.verify(noteOperationService).changeNotebook(NOTE_ID, TARGET_NOTEBOOK_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_edit_note_on_change_notebook() {
        NoteDto noteDto = buildNote(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteOperationManager.changeNotebook(WORKSPACE_ID, NOTE_ID, TARGET_NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookRetrieveService, noteOperationService);
    }

    @Test
    void should_throw_exception_when_account_has_no_access_to_target_notebook() {
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        NotebookDto targetNotebookDto = buildNotebook(TARGET_NOTEBOOK_ID, WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(TARGET_NOTEBOOK_ID)).thenReturn(targetNotebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, targetNotebookDto);

        assertThatThrownBy(() -> noteOperationManager.changeNotebook(WORKSPACE_ID, NOTE_ID, TARGET_NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteOperationService);
    }

    @Test
    void should_throw_exception_when_target_notebook_is_in_another_workspace() {
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        NotebookDto targetNotebookDto = buildNotebook(TARGET_NOTEBOOK_ID, OTHER_WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(TARGET_NOTEBOOK_ID)).thenReturn(targetNotebookDto);

        assertThatThrownBy(() -> noteOperationManager.changeNotebook(WORKSPACE_ID, NOTE_ID, TARGET_NOTEBOOK_ID))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(noteOperationService);
    }

    @Test
    void should_throw_exception_when_target_notebook_is_not_given() {
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);

        assertThatThrownBy(() -> noteOperationManager.changeNotebook(WORKSPACE_ID, NOTE_ID, null))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(notebookRetrieveService, noteOperationService);
    }

    @Test
    void should_update_note_after_edit_access_is_validated() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(NOTE_ID);
        request.setTitle("Roadmap");
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        NoteUpdateVo noteUpdateVo = new NoteUpdateVo(NOTE_ID, "Roadmap", ACCOUNT_ID, SESSION_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(noteUpdateRequestToVoConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(noteUpdateVo);

        BaseResponse response = noteOperationManager.update(WORKSPACE_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, noteAccessValidator, noteUpdateRequestToVoConverter, noteOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        inOrder.verify(noteUpdateRequestToVoConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(noteOperationService).update(noteUpdateVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_edit_note_on_update() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(NOTE_ID);
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteOperationManager.update(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteUpdateRequestToVoConverter, noteOperationService);
    }

    @Test
    void should_move_note_under_parent_after_edit_access_is_validated() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId(NOTE_ID);
        request.setParentNoteId(PARENT_NOTE_ID);
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);

        BaseResponse response = noteOperationManager.move(WORKSPACE_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, noteAccessValidator, noteOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        inOrder.verify(noteOperationService).moveTo(NOTE_ID, PARENT_NOTE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_move_note_to_notebook_root_when_parent_is_not_given() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId(NOTE_ID);
        NoteDto noteDto = buildNote(NOTEBOOK_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);

        noteOperationManager.move(WORKSPACE_ID, request);

        verify(noteOperationService).moveTo(NOTE_ID, null, ACCOUNT_ID, SESSION_ID);
    }

    @Test
    void should_throw_exception_when_account_can_not_edit_note_on_move() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId(NOTE_ID);
        NoteDto noteDto = buildNote(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteOperationManager.move(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);

        verify(noteOperationService, never()).moveTo(anyString(), any(), any(), any());
    }

    @Test
    void should_delete_note_with_a_user_action_passive_after_edit_access_is_validated() {
        NoteDto noteDto = buildNote(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = noteOperationManager.delete(WORKSPACE_ID, NOTE_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, noteAccessValidator, passiveService, noteOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(noteOperationService).delete(NOTE_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_edit_note_on_delete() {
        NoteDto noteDto = buildNote(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanEdit(ACCOUNT_ID, OTHER_WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteOperationManager.delete(OTHER_WORKSPACE_ID, NOTE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService);
        verify(noteOperationService, never()).delete(anyString(), any(), any(), any());
    }

    private NoteDto buildNote(String notebookId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setNotebookId(notebookId);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        noteDto.setOwnerId(ACCOUNT_ID);
        return noteDto;
    }

    private NotebookDto buildNotebook(String notebookId, String workspaceId) {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(notebookId);
        notebookDto.setWorkspaceId(workspaceId);
        notebookDto.setOwnerId(ACCOUNT_ID);
        return notebookDto;
    }
}
