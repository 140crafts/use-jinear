package co.jinear.core.manager.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notetag.NoteTagInitializeRequestToVoConverter;
import co.jinear.core.converter.notetag.NoteTagUpdateRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.request.notetag.AssignNoteTagRequest;
import co.jinear.core.model.request.notetag.NoteTagInitializeRequest;
import co.jinear.core.model.request.notetag.NoteTagUpdateRequest;
import co.jinear.core.model.request.notetag.UpdateNoteTagAssignmentsRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notetag.NoteTagInitializeResponse;
import co.jinear.core.model.response.notetag.NoteTagListingResponse;
import co.jinear.core.model.vo.notetag.NoteTagInitializeVo;
import co.jinear.core.model.vo.notetag.NoteTagUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.service.note.notetag.NoteTagAssignmentOperationService;
import co.jinear.core.service.note.notetag.NoteTagOperationService;
import co.jinear.core.service.note.notetag.NoteTagRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteTagManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String NOTE_ID = "note-1";
    private static final String NOTE_TAG_ID = "note-tag-1";
    private static final String OTHER_NOTE_TAG_ID = "note-tag-2";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteTagRetrieveService noteTagRetrieveService;
    @Mock
    private NoteTagOperationService noteTagOperationService;
    @Mock
    private NoteTagAssignmentOperationService noteTagAssignmentOperationService;
    @Mock
    private NoteTagInitializeRequestToVoConverter noteTagInitializeRequestToVoConverter;
    @Mock
    private NoteTagUpdateRequestToVoConverter noteTagUpdateRequestToVoConverter;
    @Mock
    private PassiveService passiveService;

    private NoteTagManager noteTagManager;

    @BeforeEach
    void setUp() {
        noteTagManager = new NoteTagManager(
                sessionInfoService,
                workspaceValidator,
                notebookAccessValidator,
                notebookRetrieveService,
                noteRetrieveService,
                noteTagRetrieveService,
                noteTagOperationService,
                noteTagAssignmentOperationService,
                noteTagInitializeRequestToVoConverter,
                noteTagUpdateRequestToVoConverter,
                passiveService
        );
    }

    @Test
    void should_create_note_tag_in_workspace_of_notebook_after_notebook_access_is_validated() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook();
        NoteTagInitializeVo noteTagInitializeVo = new NoteTagInitializeVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagInitializeRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(noteTagInitializeVo);
        when(noteTagOperationService.initialize(noteTagInitializeVo)).thenReturn(NOTE_TAG_ID);

        NoteTagInitializeResponse response = noteTagManager.create(request);

        assertThat(response.getNoteTagId()).isEqualTo(NOTE_TAG_ID);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, noteTagInitializeRequestToVoConverter, noteTagOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteTagInitializeRequestToVoConverter).convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(noteTagOperationService).initialize(noteTagInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_create() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteTagManager.create(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookAccessValidator, noteTagInitializeRequestToVoConverter, noteTagOperationService);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_create() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteTagManager.create(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteTagInitializeRequestToVoConverter, noteTagOperationService);
    }

    @Test
    void should_update_note_tag_after_access_to_its_notebook_is_validated() {
        NoteTagUpdateRequest request = new NoteTagUpdateRequest();
        request.setNoteTagId(NOTE_TAG_ID);
        NoteTagDto noteTagDto = buildNoteTag();
        NotebookDto notebookDto = buildNotebook();
        NoteTagUpdateVo noteTagUpdateVo = new NoteTagUpdateVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteTagRetrieveService.retrieve(NOTE_TAG_ID)).thenReturn(noteTagDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagUpdateRequestToVoConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(noteTagUpdateVo);

        BaseResponse response = noteTagManager.update(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteTagRetrieveService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, noteTagUpdateRequestToVoConverter, noteTagOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteTagRetrieveService).retrieve(NOTE_TAG_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteTagUpdateRequestToVoConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(noteTagOperationService).update(noteTagUpdateVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_update() {
        NoteTagUpdateRequest request = new NoteTagUpdateRequest();
        request.setNoteTagId(NOTE_TAG_ID);
        NoteTagDto noteTagDto = buildNoteTag();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteTagRetrieveService.retrieve(NOTE_TAG_ID)).thenReturn(noteTagDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteTagManager.update(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteTagUpdateRequestToVoConverter, noteTagOperationService);
    }

    @Test
    void should_delete_note_tag_with_a_user_action_passive() {
        NoteTagDto noteTagDto = buildNoteTag();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteTagRetrieveService.retrieve(NOTE_TAG_ID)).thenReturn(noteTagDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = noteTagManager.delete(NOTE_TAG_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteTagRetrieveService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, passiveService, noteTagOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteTagRetrieveService).retrieve(NOTE_TAG_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(noteTagOperationService).delete(NOTE_TAG_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_delete() {
        NoteTagDto noteTagDto = buildNoteTag();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteTagRetrieveService.retrieve(NOTE_TAG_ID)).thenReturn(noteTagDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteTagManager.delete(NOTE_TAG_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService, noteTagOperationService);
    }

    @Test
    void should_list_notebook_tags_after_notebook_access_is_validated() {
        NotebookDto notebookDto = buildNotebook();
        NoteTagDto noteTagDto = buildNoteTag();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagRetrieveService.retrieveNotebookTags(NOTEBOOK_ID)).thenReturn(List.of(noteTagDto));

        NoteTagListingResponse response = noteTagManager.list(NOTEBOOK_ID);

        assertThat(response.getNoteTagDtoList()).containsExactly(noteTagDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, noteTagRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteTagRetrieveService).retrieveNotebookTags(NOTEBOOK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_list() {
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteTagManager.list(NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteTagRetrieveService);
    }

    @Test
    void should_assign_tag_of_the_same_notebook_to_note() {
        AssignNoteTagRequest request = buildAssignRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(true);

        BaseResponse response = noteTagManager.assign(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, noteTagRetrieveService, noteTagAssignmentOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteTagRetrieveService).existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID);
        inOrder.verify(noteTagAssignmentOperationService).assign(noteDto, NOTE_TAG_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_assigned_tag_is_not_in_the_notebook_of_the_note() {
        AssignNoteTagRequest request = buildAssignRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(false);

        assertThatThrownBy(() -> noteTagManager.assign(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(noteTagAssignmentOperationService);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_assign() {
        AssignNoteTagRequest request = buildAssignRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteTagManager.assign(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteTagRetrieveService, noteTagAssignmentOperationService);
    }

    @Test
    void should_replace_assignments_and_assign_the_passive_to_the_caller_when_some_were_removed() {
        UpdateNoteTagAssignmentsRequest request = buildUpdateAssignmentsRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(OTHER_NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteTagAssignmentOperationService.updateAs(noteDto, List.of(NOTE_TAG_ID, OTHER_NOTE_TAG_ID), ACCOUNT_ID, SESSION_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = noteTagManager.updateAssignments(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, noteTagRetrieveService, noteTagAssignmentOperationService, passiveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteTagRetrieveService).existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID);
        inOrder.verify(noteTagRetrieveService).existsByNoteTagIdAndNotebookId(OTHER_NOTE_TAG_ID, NOTEBOOK_ID);
        inOrder.verify(noteTagAssignmentOperationService).updateAs(noteDto, List.of(NOTE_TAG_ID, OTHER_NOTE_TAG_ID), ACCOUNT_ID, SESSION_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_assign_passive_ownership_when_no_assignment_was_removed() {
        UpdateNoteTagAssignmentsRequest request = buildUpdateAssignmentsRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(OTHER_NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteTagAssignmentOperationService.updateAs(noteDto, List.of(NOTE_TAG_ID, OTHER_NOTE_TAG_ID), ACCOUNT_ID, SESSION_ID)).thenReturn(null);

        noteTagManager.updateAssignments(request);

        verifyNoInteractions(passiveService);
    }

    @Test
    void should_throw_exception_when_one_of_the_new_tags_is_not_in_the_notebook_of_the_note() {
        UpdateNoteTagAssignmentsRequest request = buildUpdateAssignmentsRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteTagRetrieveService.existsByNoteTagIdAndNotebookId(OTHER_NOTE_TAG_ID, NOTEBOOK_ID)).thenReturn(false);

        assertThatThrownBy(() -> noteTagManager.updateAssignments(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(noteTagAssignmentOperationService, passiveService);
    }

    @Test
    void should_unassign_tag_with_a_user_action_passive() {
        AssignNoteTagRequest request = buildAssignRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = noteTagManager.unassign(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, passiveService, noteTagAssignmentOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(noteTagAssignmentOperationService).unassign(noteDto, NOTE_TAG_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_unassign() {
        AssignNoteTagRequest request = buildAssignRequest();
        NoteDto noteDto = buildNote();
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteTagManager.unassign(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService);
        verifyNoInteractions(noteTagAssignmentOperationService);
    }

    private AssignNoteTagRequest buildAssignRequest() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(NOTE_ID);
        request.setNoteTagId(NOTE_TAG_ID);
        return request;
    }

    private UpdateNoteTagAssignmentsRequest buildUpdateAssignmentsRequest() {
        UpdateNoteTagAssignmentsRequest request = new UpdateNoteTagAssignmentsRequest();
        request.setNoteId(NOTE_ID);
        request.setNoteTagIds(List.of(NOTE_TAG_ID, OTHER_NOTE_TAG_ID));
        return request;
    }

    private NoteDto buildNote() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setNotebookId(NOTEBOOK_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        return noteDto;
    }

    private NoteTagDto buildNoteTag() {
        NoteTagDto noteTagDto = new NoteTagDto();
        noteTagDto.setNoteTagId(NOTE_TAG_ID);
        noteTagDto.setNotebookId(NOTEBOOK_ID);
        return noteTagDto;
    }

    private NotebookDto buildNotebook() {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(NOTEBOOK_ID);
        notebookDto.setWorkspaceId(WORKSPACE_ID);
        return notebookDto;
    }
}
