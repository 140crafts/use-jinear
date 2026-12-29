package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter;
import co.jinear.core.converter.task.TaskBoardEntryInitializeRequestConverter;
import co.jinear.core.converter.task.TaskDtoToTaskBoardEntryDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.request.task.TaskBoardEntryFilterRequest;
import co.jinear.core.model.request.task.TaskBoardEntryInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskBoardEntryPaginatedResponse;
import co.jinear.core.model.vo.task.InitializeTaskBoardEntryVo;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryOperationService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldFilterValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import static co.jinear.core.task.HiddenRelatedTaskFixture.PROJECT_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskBoardEntryManagerTest extends BaseTest {

    private static final String SESSION_ID = "session-1";
    private static final String BOARD_ID = "board-1";
    private static final String ENTRY_ID = "entry-1";
    private static final String TASK_ID = "task-1";
    private static final String BOARD_CLOSED_MESSAGE = "task-board.entry.board-closed";

    @Mock
    private TaskBoardAccessValidator taskBoardAccessValidator;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskBoardEntryOperationService taskBoardEntryOperationService;
    @Mock
    private TaskBoardEntryRetrieveService taskBoardEntryRetrieveService;
    @Mock
    private TaskBoardEntryInitializeRequestConverter taskBoardEntryInitializeRequestConverter;
    @Mock
    private PassiveService passiveService;
    @Mock
    private TaskBoardRetrieveService taskBoardRetrieveService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter taskBoardEntryFilterRequestToTaskSearchFilterVoConverter;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskListingService taskListingService;

    @Mock
    private TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;

    private TaskBoardEntryManager taskBoardEntryManager;

    @BeforeEach
    void setUp() {
        taskBoardEntryManager = new TaskBoardEntryManager(
                taskBoardAccessValidator,
                taskAccessValidator,
                sessionInfoService,
                taskBoardEntryOperationService,
                taskBoardEntryRetrieveService,
                taskBoardEntryInitializeRequestConverter,
                passiveService,
                taskBoardRetrieveService,
                taskActivityService,
                taskRetrieveService,
                taskBoardEntryFilterRequestToTaskSearchFilterVoConverter,
                projectMemberRetrieveService,
                taskListingService,
                new TaskDtoToTaskBoardEntryDtoConverter(),
                maskServiceThatRetrievesMembershipsFrom(projectMemberRetrieveService),
                taskCustomFieldFilterValidator
        );
    }

    @Test
    void should_initialize_entry_and_write_activity_when_board_is_open() {
        stubSession();
        TaskBoardEntryInitializeRequest request = initializeRequest();
        TaskBoardDto taskBoardDto = boardWithState(TaskBoardStateType.OPEN);
        InitializeTaskBoardEntryVo initializeTaskBoardEntryVo = new InitializeTaskBoardEntryVo();
        TaskBoardEntryDto boardEntryDto = entryDto();
        TaskDto taskDto = new TaskDto();
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(taskBoardDto);
        when(taskBoardEntryInitializeRequestConverter.convert(request)).thenReturn(initializeTaskBoardEntryVo);
        when(taskBoardEntryOperationService.initialize(initializeTaskBoardEntryVo)).thenReturn(boardEntryDto);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);

        BaseResponse response = taskBoardEntryManager.initializeTaskBoardEntry(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskBoardRetrieveService, taskBoardAccessValidator, taskAccessValidator, taskBoardEntryInitializeRequestConverter, taskBoardEntryOperationService, taskRetrieveService, taskActivityService);
        inOrder.verify(taskBoardRetrieveService).retrieve(BOARD_ID);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardAccess(taskBoardDto, VIEWER);
        inOrder.verify(taskAccessValidator).validateTaskAccess(VIEWER, TASK_ID);
        inOrder.verify(taskBoardEntryInitializeRequestConverter).convert(request);
        inOrder.verify(taskBoardEntryOperationService).initialize(initializeTaskBoardEntryVo);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskActivityService).initializeTaskAddedToTaskBoardActivity(VIEWER, SESSION_ID, taskDto, BOARD_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_initializing_entry_on_closed_board() {
        stubSession();
        TaskBoardEntryInitializeRequest request = initializeRequest();
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(boardWithState(TaskBoardStateType.CLOSED));

        assertThatThrownBy(() -> taskBoardEntryManager.initializeTaskBoardEntry(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(BOARD_CLOSED_MESSAGE);

        verifyNoInteractions(taskBoardEntryOperationService, taskBoardAccessValidator, taskActivityService);
    }

    @Test
    void should_throw_exception_when_initializing_entry_without_board_access() {
        stubSession();
        TaskBoardEntryInitializeRequest request = initializeRequest();
        TaskBoardDto taskBoardDto = boardWithState(TaskBoardStateType.OPEN);
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(taskBoardDto);
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(taskBoardDto, VIEWER);

        assertThatThrownBy(() -> taskBoardEntryManager.initializeTaskBoardEntry(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskAccessValidator, taskBoardEntryOperationService, taskActivityService);
    }

    @Test
    void should_throw_exception_when_initializing_entry_without_task_access() {
        stubSession();
        TaskBoardEntryInitializeRequest request = initializeRequest();
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(boardWithState(TaskBoardStateType.OPEN));
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(VIEWER, TASK_ID);

        assertThatThrownBy(() -> taskBoardEntryManager.initializeTaskBoardEntry(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardEntryOperationService, taskActivityService);
    }

    @Test
    void should_delete_entry_assign_ownership_and_write_activity() {
        stubSession();
        stubOpenBoardEntry();
        TaskBoardEntryDto deletedEntry = entryDto();
        deletedEntry.setPassiveId("passive-1");
        when(taskBoardEntryOperationService.deleteEntry(ENTRY_ID)).thenReturn(deletedEntry);

        BaseResponse response = taskBoardEntryManager.deleteTaskBoardEntry(ENTRY_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskBoardEntryOperationService, passiveService, taskActivityService);
        inOrder.verify(taskBoardEntryOperationService).deleteEntry(ENTRY_ID);
        inOrder.verify(passiveService).assignOwnership("passive-1", VIEWER);
        inOrder.verify(taskActivityService).initializeTaskRemovedFromTaskBoardActivity(VIEWER, SESSION_ID, deletedEntry);
    }

    @Test
    void should_throw_exception_when_deleting_entry_of_closed_board() {
        stubSession();
        stubEntryOnBoardWithState(TaskBoardStateType.CLOSED);

        assertThatThrownBy(() -> taskBoardEntryManager.deleteTaskBoardEntry(ENTRY_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage(BOARD_CLOSED_MESSAGE);

        verifyNoInteractions(taskBoardEntryOperationService, passiveService, taskActivityService);
    }

    @Test
    void should_throw_exception_when_deleting_entry_without_board_access() {
        stubSession();
        TaskBoardEntryDto taskBoardEntryDto = entryDto();
        when(taskBoardEntryRetrieveService.retrieve(ENTRY_ID)).thenReturn(taskBoardEntryDto);
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(BOARD_ID, VIEWER);

        assertThatThrownBy(() -> taskBoardEntryManager.deleteTaskBoardEntry(ENTRY_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardEntryOperationService, passiveService, taskActivityService);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void should_apply_order_when_order_is_inside_the_board(int newOrder) {
        stubSession();
        stubOpenBoardEntry();
        stubLastOrder(2);
        TaskBoardEntryDto changedEntry = entryDto();
        when(taskBoardEntryOperationService.changeOrder(ENTRY_ID, newOrder)).thenReturn(changedEntry);

        BaseResponse response = taskBoardEntryManager.changeOrder(ENTRY_ID, newOrder);

        assertThat(response).isNotNull();
        Mockito.verify(taskBoardEntryOperationService).changeOrder(ENTRY_ID, newOrder);
        Mockito.verify(taskActivityService).initializeTaskOrderChangedOnTaskBoardActivity(VIEWER, SESSION_ID, changedEntry);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 3, 99})
    void should_throw_exception_when_order_is_outside_the_board(int newOrder) {
        stubSession();
        stubOpenBoardEntry();
        stubLastOrder(2);

        assertThatThrownBy(() -> taskBoardEntryManager.changeOrder(ENTRY_ID, newOrder))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task-board.entry.order-out-of-range");

        verifyNoInteractions(taskBoardEntryOperationService, taskActivityService);
    }

    @Test
    void should_throw_exception_when_changing_order_on_closed_board() {
        stubSession();
        stubEntryOnBoardWithState(TaskBoardStateType.CLOSED);

        assertThatThrownBy(() -> taskBoardEntryManager.changeOrder(ENTRY_ID, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessage(BOARD_CLOSED_MESSAGE);

        verifyNoInteractions(taskBoardEntryOperationService, taskActivityService);
    }

    @Test
    void should_change_filtered_order_and_write_activity() {
        stubSession();
        stubOpenBoardEntry();
        TaskBoardEntryDto changedEntry = entryDto();
        when(taskBoardEntryOperationService.changeFilteredOrder(ENTRY_ID, "before-1", "after-1")).thenReturn(changedEntry);

        BaseResponse response = taskBoardEntryManager.changeFilteredOrder(ENTRY_ID, "before-1", "after-1");

        assertThat(response).isNotNull();
        Mockito.verify(taskActivityService).initializeTaskOrderChangedOnTaskBoardActivity(VIEWER, SESSION_ID, changedEntry);
    }

    @Test
    void should_throw_exception_when_both_neighbours_of_filtered_order_are_blank() {
        assertThatThrownBy(() -> taskBoardEntryManager.changeFilteredOrder(ENTRY_ID, " ", null))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(taskBoardEntryOperationService, taskActivityService, sessionInfoService);
    }

    @Test
    void should_throw_exception_when_changing_filtered_order_on_closed_board() {
        stubSession();
        stubEntryOnBoardWithState(TaskBoardStateType.CLOSED);

        assertThatThrownBy(() -> taskBoardEntryManager.changeFilteredOrder(ENTRY_ID, "before-1", null))
                .isInstanceOf(BusinessException.class)
                .hasMessage(BOARD_CLOSED_MESSAGE);

        verifyNoInteractions(taskBoardEntryOperationService, taskActivityService);
    }

    @Test
    void should_mask_related_tasks_hidden_from_viewer_in_filtered_entries_with_membership_already_retrieved() {
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        TaskBoardDto board = new TaskBoardDto();
        board.setTaskBoardId(BOARD_ID);
        board.setWorkspaceId(WORKSPACE_ID);
        board.setProjectId(PROJECT_ID);
        PlainTaskBoardEntryDto entryOnBoard = new PlainTaskBoardEntryDto();
        entryOnBoard.setTaskBoardEntryId(ENTRY_ID);
        entryOnBoard.setTaskBoardId(BOARD_ID);
        TaskDto taskOnBoard = taskOfViewerWithASubtaskOfSomeoneElse();
        taskOnBoard.setTaskBoardEntries(Set.of(entryOnBoard));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(board);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, VIEWER)).thenReturn(Optional.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks()));
        when(taskBoardEntryFilterRequestToTaskSearchFilterVoConverter.convert(Mockito.eq(BOARD_ID), Mockito.any(), Mockito.eq(0), Mockito.anyList())).thenReturn(taskSearchFilterVo);
        when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(new PageImpl<>(List.of(taskOnBoard)));

        TaskBoardEntryPaginatedResponse response = taskBoardEntryManager.filterFromTaskBoard(BOARD_ID, new TaskBoardEntryFilterRequest(), 0);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getTaskListEntryDtoPageDto().getContent().getFirst().getTask());
        Mockito.verify(projectMemberRetrieveService, never()).retrieveMemberships(Mockito.any(), Mockito.any(), Mockito.any());
    }

    @Test
    void should_refuse_filter_when_a_custom_field_filter_is_not_valid_in_project_of_board() {
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        TaskBoardDto board = new TaskBoardDto();
        board.setTaskBoardId(BOARD_ID);
        board.setWorkspaceId(WORKSPACE_ID);
        board.setProjectId(PROJECT_ID);
        List<TaskCustomFieldFilterVo> customFieldFilters = List.of(new TaskCustomFieldFilterVo());
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        taskSearchFilterVo.setCustomFieldFilters(customFieldFilters);
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(board);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, VIEWER)).thenReturn(Optional.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks()));
        when(taskBoardEntryFilterRequestToTaskSearchFilterVoConverter.convert(Mockito.eq(BOARD_ID), Mockito.any(), Mockito.eq(0), Mockito.anyList())).thenReturn(taskSearchFilterVo);
        doThrow(new BusinessException("task.custom-field.filter.field-not-available")).when(taskCustomFieldFilterValidator).validateFieldsAreAvailableAndFiltersMatchFieldTypes(customFieldFilters, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardEntryManager.filterFromTaskBoard(BOARD_ID, new TaskBoardEntryFilterRequest(), 0))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.filter.field-not-available");

        verifyNoInteractions(taskListingService);
    }

    @Test
    void should_throw_exception_when_filtering_entries_without_board_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        TaskBoardDto board = boardWithState(TaskBoardStateType.OPEN);
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(board);
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(board, VIEWER);

        assertThatThrownBy(() -> taskBoardEntryManager.filterFromTaskBoard(BOARD_ID, new TaskBoardEntryFilterRequest(), 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskListingService, projectMemberRetrieveService);
    }

    @Test
    void should_throw_exception_when_filtering_entries_without_project_membership() {
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        TaskBoardDto board = new TaskBoardDto();
        board.setTaskBoardId(BOARD_ID);
        board.setWorkspaceId(WORKSPACE_ID);
        board.setProjectId(PROJECT_ID);
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(board);
        when(projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, VIEWER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskBoardEntryManager.filterFromTaskBoard(BOARD_ID, new TaskBoardEntryFilterRequest(), 0))
                .isInstanceOf(NoSuchElementException.class);

        verifyNoInteractions(taskListingService);
    }

    private void stubSession() {
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
    }

    private void stubOpenBoardEntry() {
        stubEntryOnBoardWithState(TaskBoardStateType.OPEN);
    }

    private void stubEntryOnBoardWithState(TaskBoardStateType state) {
        TaskBoardEntryDto taskBoardEntryDto = entryDto();
        PlainTaskBoardEntryDto plainEntry = new PlainTaskBoardEntryDto();
        plainEntry.setTaskBoard(boardWithState(state));
        when(taskBoardEntryRetrieveService.retrieve(ENTRY_ID)).thenReturn(taskBoardEntryDto);
        when(taskBoardEntryRetrieveService.retrievePlain(ENTRY_ID)).thenReturn(plainEntry);
    }

    private void stubLastOrder(Integer lastOrder) {
        when(taskBoardEntryRetrieveService.retrieveLastOrder(BOARD_ID)).thenReturn(lastOrder);
    }

    private TaskBoardEntryInitializeRequest initializeRequest() {
        TaskBoardEntryInitializeRequest request = new TaskBoardEntryInitializeRequest();
        request.setTaskBoardId(BOARD_ID);
        request.setTaskId(TASK_ID);
        return request;
    }

    private TaskBoardDto boardWithState(TaskBoardStateType state) {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setTaskBoardId(BOARD_ID);
        taskBoardDto.setState(state);
        return taskBoardDto;
    }

    private TaskBoardEntryDto entryDto() {
        TaskBoardEntryDto taskBoardEntryDto = new TaskBoardEntryDto();
        taskBoardEntryDto.setTaskBoardEntryId(ENTRY_ID);
        taskBoardEntryDto.setTaskBoardId(BOARD_ID);
        taskBoardEntryDto.setTaskId(TASK_ID);
        return taskBoardEntryDto;
    }
}
