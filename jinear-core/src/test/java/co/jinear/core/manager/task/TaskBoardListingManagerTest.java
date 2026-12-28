package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDetailedDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.response.task.TaskAndTaskBoardRelationResponse;
import co.jinear.core.model.response.task.TaskBoardListingPaginatedResponse;
import co.jinear.core.model.response.task.TaskBoardRetrieveResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.board.TaskBoardListingService;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryListingService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.PROJECT_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.viewerSeesOnlyTheirOwnTasksInTheProject;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskBoardListingManagerTest extends BaseTest {

    private static final String BOARD_ID = "board-1";
    private static final String TASK_ID = "task-of-viewer";

    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskBoardListingService taskBoardListingService;
    @Mock
    private TaskBoardRetrieveService taskBoardRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskBoardEntryListingService taskBoardEntryListingService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private TaskBoardListingManager taskBoardListingManager;

    @BeforeEach
    void setUp() {
        taskBoardListingManager = new TaskBoardListingManager(
                workspaceValidator,
                projectAccessValidator,
                sessionInfoService,
                taskBoardListingService,
                taskBoardRetrieveService,
                taskAccessValidator,
                taskBoardEntryListingService,
                taskRetrieveService,
                maskServiceThatRetrievesMembershipsFrom(projectMemberRetrieveService)
        );
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
    }

    @Test
    void should_retrieve_board_after_project_access_is_validated() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setProjectId(PROJECT_ID);
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(taskBoardDto);

        TaskBoardRetrieveResponse response = taskBoardListingManager.retrieve(BOARD_ID);

        assertThat(response.getTaskBoardDto()).isSameAs(taskBoardDto);
        InOrder inOrder = Mockito.inOrder(taskBoardRetrieveService, projectAccessValidator);
        inOrder.verify(taskBoardRetrieveService).retrieve(BOARD_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(VIEWER, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_board_without_project_access() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setProjectId(PROJECT_ID);
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(taskBoardDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(VIEWER, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardListingManager.retrieve(BOARD_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_retrieve_all_boards_of_project_page() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        Page<TaskBoardDto> boardPage = new PageImpl<>(List.of(taskBoardDto));
        when(taskBoardListingService.retrieveTaskBoards(WORKSPACE_ID, PROJECT_ID, 2)).thenReturn(boardPage);

        TaskBoardListingPaginatedResponse response = taskBoardListingManager.retrieveAllByProject(WORKSPACE_ID, PROJECT_ID, 2);

        assertThat(response.getTaskListDetailedDtoPageDto().getContent()).containsExactly(taskBoardDto);
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, taskBoardListingService);
        inOrder.verify(projectAccessValidator).validateProjectAccess(VIEWER, PROJECT_ID);
        inOrder.verify(taskBoardListingService).retrieveTaskBoards(WORKSPACE_ID, PROJECT_ID, 2);
    }

    @Test
    void should_throw_exception_when_listing_boards_of_project_without_project_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(VIEWER, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardListingManager.retrieveAllByProject(WORKSPACE_ID, PROJECT_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardListingService);
    }

    @Test
    void should_filter_boards_of_workspace_by_name() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(taskBoardListingService.retrieveTaskBoardsFilterByName(WORKSPACE_ID, "sprint", 0)).thenReturn(new PageImpl<>(List.of(taskBoardDto)));

        TaskBoardListingPaginatedResponse response = taskBoardListingManager.filterAllByName(WORKSPACE_ID, "sprint", 0);

        assertThat(response.getTaskListDetailedDtoPageDto().getContent()).containsExactly(taskBoardDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, taskBoardListingService);
        inOrder.verify(workspaceValidator).validateHasAccess(VIEWER, WORKSPACE_ID);
        inOrder.verify(taskBoardListingService).retrieveTaskBoardsFilterByName(WORKSPACE_ID, "sprint", 0);
    }

    @Test
    void should_throw_exception_when_filtering_boards_of_workspace_without_workspace_access() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(VIEWER, WORKSPACE_ID);

        assertThatThrownBy(() -> taskBoardListingManager.filterAllByName(WORKSPACE_ID, "sprint", 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardListingService);
    }

    @Test
    void should_filter_boards_of_project_by_name() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(taskBoardListingService.retrieveTaskBoardsFilterByProjectAndName(WORKSPACE_ID, PROJECT_ID, "sprint", 1)).thenReturn(new PageImpl<>(List.of(taskBoardDto)));

        TaskBoardListingPaginatedResponse response = taskBoardListingManager.filterAllByProjectAndName(WORKSPACE_ID, PROJECT_ID, "sprint", 1);

        assertThat(response.getTaskListDetailedDtoPageDto().getContent()).containsExactly(taskBoardDto);
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, taskBoardListingService);
        inOrder.verify(projectAccessValidator).validateProjectAccess(VIEWER, PROJECT_ID);
        inOrder.verify(taskBoardListingService).retrieveTaskBoardsFilterByProjectAndName(WORKSPACE_ID, PROJECT_ID, "sprint", 1);
    }

    @Test
    void should_throw_exception_when_filtering_boards_of_project_without_project_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(VIEWER, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardListingManager.filterAllByProjectAndName(WORKSPACE_ID, PROJECT_ID, "sprint", 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardListingService);
    }

    @Test
    void should_mask_related_tasks_hidden_from_viewer_in_boards_of_task() {
        TaskDto plainTask = plainTask();
        TaskBoardEntryDetailedDto entry = entryOnBoardWithMaskableTask();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(plainTask);
        when(taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask(TASK_ID)).thenReturn(List.of(entry));
        when(taskBoardListingService.retrieveTaskBoardsExcludingSome(List.of(BOARD_ID), WORKSPACE_ID, PROJECT_ID, 0)).thenReturn(Page.empty());
        viewerSeesOnlyTheirOwnTasksInTheProject(projectMemberRetrieveService);

        TaskAndTaskBoardRelationResponse response = taskBoardListingManager.retrieveTasksBoardAndRecentBoards(TASK_ID, null);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getTaskAndTaskBoardRelation().getAlreadyAddedBoards().getFirst().getTask());
        Mockito.verify(taskAccessValidator).validateTaskAccess(VIEWER, plainTask);
    }

    @Test
    void should_exclude_boards_of_task_and_filter_by_name_when_name_is_given() {
        TaskDto plainTask = plainTask();
        TaskBoardEntryDetailedDto entry = entryOnBoardWithMaskableTask();
        TaskBoardDto recentBoard = new TaskBoardDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(plainTask);
        when(taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask(TASK_ID)).thenReturn(List.of(entry));
        when(taskBoardListingService.retrieveTaskBoardsExcludingSomeAndFilterByName(List.of(BOARD_ID), WORKSPACE_ID, PROJECT_ID, "sprint", 0)).thenReturn(new PageImpl<>(List.of(recentBoard)));
        viewerSeesOnlyTheirOwnTasksInTheProject(projectMemberRetrieveService);

        TaskAndTaskBoardRelationResponse response = taskBoardListingManager.retrieveTasksBoardAndRecentBoards(TASK_ID, "sprint");

        assertThat(response.getTaskAndTaskBoardRelation().getRecentBoards().getContent()).containsExactly(recentBoard);
        Mockito.verify(taskBoardListingService, Mockito.never()).retrieveTaskBoardsExcludingSome(Mockito.anyList(), Mockito.any(), Mockito.any(), Mockito.anyInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void should_ignore_blank_name_and_list_all_project_boards_when_task_is_on_no_board(String blankName) {
        TaskDto plainTask = plainTask();
        TaskBoardDto recentBoard = new TaskBoardDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(plainTask);
        when(taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask(TASK_ID)).thenReturn(List.of());
        when(taskBoardListingService.retrieveTaskBoards(WORKSPACE_ID, PROJECT_ID, 0)).thenReturn(new PageImpl<>(List.of(recentBoard)));

        TaskAndTaskBoardRelationResponse response = taskBoardListingManager.retrieveTasksBoardAndRecentBoards(TASK_ID, blankName);

        assertThat(response.getTaskAndTaskBoardRelation().getAlreadyAddedBoards()).isEmpty();
        assertThat(response.getTaskAndTaskBoardRelation().getRecentBoards().getContent()).containsExactly(recentBoard);
    }

    @Test
    void should_throw_exception_when_retrieving_boards_of_task_without_task_access() {
        TaskDto plainTask = plainTask();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(plainTask);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(VIEWER, plainTask);

        assertThatThrownBy(() -> taskBoardListingManager.retrieveTasksBoardAndRecentBoards(TASK_ID, null))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardEntryListingService, taskBoardListingService);
    }

    private TaskDto plainTask() {
        TaskDto plainTask = new TaskDto();
        plainTask.setWorkspaceId(WORKSPACE_ID);
        plainTask.setProjectId(PROJECT_ID);
        return plainTask;
    }

    private TaskBoardEntryDetailedDto entryOnBoardWithMaskableTask() {
        TaskBoardEntryDetailedDto entry = new TaskBoardEntryDetailedDto();
        entry.setTaskBoardId(BOARD_ID);
        entry.setTask(taskOfViewerWithASubtaskOfSomeoneElse());
        return entry;
    }
}
