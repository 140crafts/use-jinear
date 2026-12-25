package co.jinear.core.manager.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.TaskLinkingNoteDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.TaskLinkingNoteDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.response.note.TaskLinkingNoteListResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import co.jinear.core.validator.task.TaskProjectVisibilityTypeAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskLinkingNoteManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String TASK_OWNER_ID = "task-owner";
    private static final String TASK_ASSIGNEE_ID = "task-assignee";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskProjectVisibilityTypeAccessValidator projectVisibilityTypeAccessValidator;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteAccessValidator noteAccessValidator;
    @Mock
    private TaskLinkingNoteDtoConverter taskLinkingNoteDtoConverter;

    private TaskLinkingNoteManager taskLinkingNoteManager;

    @BeforeEach
    void setUp() {
        taskLinkingNoteManager = new TaskLinkingNoteManager(
                sessionInfoService,
                taskRetrieveService,
                workspaceValidator,
                projectMemberRetrieveService,
                projectVisibilityTypeAccessValidator,
                noteRetrieveService,
                noteAccessValidator,
                taskLinkingNoteDtoConverter
        );
    }

    @Test
    void should_return_only_readable_notes_linking_the_task() {
        TaskDto taskDto = buildTask();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        NoteDto readableNoteDto = new NoteDto();
        NoteDto hiddenNoteDto = new NoteDto();
        List<NoteDto> linkingNotes = List.of(readableNoteDto, hiddenNoteDto);
        List<NoteDto> readableNotes = List.of(readableNoteDto);
        TaskLinkingNoteDto taskLinkingNoteDto = new TaskLinkingNoteDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(noteRetrieveService.retrieveAllLinkingTask(TASK_ID, WORKSPACE_ID)).thenReturn(linkingNotes);
        when(noteAccessValidator.filterReadable(ACCOUNT_ID, WORKSPACE_ID, linkingNotes)).thenReturn(readableNotes);
        when(taskLinkingNoteDtoConverter.convert(readableNoteDto)).thenReturn(taskLinkingNoteDto);

        TaskLinkingNoteListResponse response = taskLinkingNoteManager.retrieveNotesLinkingTask(TASK_ID);

        assertThat(response.getTaskLinkingNoteDtos()).containsExactly(taskLinkingNoteDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, taskRetrieveService, workspaceValidator, projectMemberRetrieveService, projectVisibilityTypeAccessValidator, noteRetrieveService, noteAccessValidator, taskLinkingNoteDtoConverter);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);
        inOrder.verify(projectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, TASK_OWNER_ID, TASK_ASSIGNEE_ID);
        inOrder.verify(noteRetrieveService).retrieveAllLinkingTask(TASK_ID, WORKSPACE_ID);
        inOrder.verify(noteAccessValidator).filterReadable(ACCOUNT_ID, WORKSPACE_ID, linkingNotes);
        inOrder.verify(taskLinkingNoteDtoConverter).convert(readableNoteDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_access_to_task_workspace() {
        TaskDto taskDto = buildTask();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskLinkingNoteManager.retrieveNotesLinkingTask(TASK_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService, noteRetrieveService, noteAccessValidator);
    }

    @Test
    void should_throw_exception_without_a_note_query_when_account_is_not_in_task_project() {
        TaskDto taskDto = buildTask();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskLinkingNoteManager.retrieveNotesLinkingTask(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectVisibilityTypeAccessValidator, noteRetrieveService, noteAccessValidator);
    }

    @Test
    void should_throw_exception_without_a_note_query_when_project_visibility_hides_the_task() {
        TaskDto taskDto = buildTask();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(projectMemberDto));
        doThrow(new NoAccessException()).when(projectVisibilityTypeAccessValidator).validateTaskAccess(ACCOUNT_ID, projectMemberDto, TASK_OWNER_ID, TASK_ASSIGNEE_ID);

        assertThatThrownBy(() -> taskLinkingNoteManager.retrieveNotesLinkingTask(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteRetrieveService, noteAccessValidator);
    }

    private TaskDto buildTask() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        taskDto.setProjectId(PROJECT_ID);
        taskDto.setOwnerId(TASK_OWNER_ID);
        taskDto.setAssignedTo(TASK_ASSIGNEE_ID);
        return taskDto;
    }
}
