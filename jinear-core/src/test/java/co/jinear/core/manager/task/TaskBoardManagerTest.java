package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskBoardInitializeRequestConverter;
import co.jinear.core.converter.task.TaskBoardUpdateRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.request.task.TaskBoardInitializeRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateColorRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateDueDateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateStateRequest;
import co.jinear.core.model.request.task.TaskBoardUpdateTitleRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskBoardResponse;
import co.jinear.core.model.vo.task.InitializeTaskBoardVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardColorVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardDueDateVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardStateVo;
import co.jinear.core.model.vo.task.UpdateTaskBoardTitleVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.board.TaskBoardOperationService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskBoardManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_BOARD_ID = "board-1";
    private static final String INVALID_COLOR_MESSAGE = "common.error.invalid-color";

    @Mock
    private TaskBoardOperationService taskBoardOperationService;
    @Mock
    private TaskBoardAccessValidator taskBoardAccessValidator;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ColorValidator colorValidator;
    @Mock
    private TaskBoardInitializeRequestConverter taskBoardInitializeRequestConverter;
    @Mock
    private TaskBoardUpdateRequestConverter taskBoardUpdateRequestConverter;

    private TaskBoardManager taskBoardManager;

    @BeforeEach
    void setUp() {
        taskBoardManager = new TaskBoardManager(
                taskBoardOperationService,
                taskBoardAccessValidator,
                sessionInfoService,
                projectAccessValidator,
                colorValidator,
                taskBoardInitializeRequestConverter,
                taskBoardUpdateRequestConverter
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
    }

    @Test
    void should_initialize_task_board_after_project_access_and_color_are_validated() {
        TaskBoardInitializeRequest request = initializeRequest("FF6600");
        InitializeTaskBoardVo initializeTaskBoardVo = new InitializeTaskBoardVo();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setTaskBoardId(TASK_BOARD_ID);
        when(taskBoardInitializeRequestConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(initializeTaskBoardVo);
        when(taskBoardOperationService.initializeTaskBoard(initializeTaskBoardVo)).thenReturn(taskBoardDto);

        TaskBoardResponse response = taskBoardManager.initializeTaskBoard(request);

        assertThat(response.getTaskBoardDto()).isSameAs(taskBoardDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectAccessValidator, colorValidator, taskBoardInitializeRequestConverter, taskBoardOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(colorValidator).validateHexColorIfPresent("FF6600");
        inOrder.verify(taskBoardInitializeRequestConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(taskBoardOperationService).initializeTaskBoard(initializeTaskBoardVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_initializing_board_without_project_access() {
        TaskBoardInitializeRequest request = initializeRequest("FF6600");
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardManager.initializeTaskBoard(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(colorValidator, taskBoardOperationService);
    }

    @Test
    void should_throw_exception_when_initializing_board_with_color_that_is_not_hex() {
        TaskBoardInitializeRequest request = initializeRequest("ZZZZZZ");
        doThrow(new BusinessException(INVALID_COLOR_MESSAGE)).when(colorValidator).validateHexColorIfPresent("ZZZZZZ");

        assertThatThrownBy(() -> taskBoardManager.initializeTaskBoard(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_COLOR_MESSAGE);

        verifyNoInteractions(taskBoardOperationService);
    }

    @Test
    void should_update_due_date_after_board_access_is_validated() {
        TaskBoardUpdateDueDateRequest request = new TaskBoardUpdateDueDateRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        request.setDueDate(ZonedDateTime.parse("2026-03-01T10:00:00Z"));
        UpdateTaskBoardDueDateVo updateTaskBoardDueDateVo = new UpdateTaskBoardDueDateVo();
        when(taskBoardUpdateRequestConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(updateTaskBoardDueDateVo);

        BaseResponse response = taskBoardManager.updateDueDate(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskBoardAccessValidator, taskBoardUpdateRequestConverter, taskBoardOperationService);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardAccess(TASK_BOARD_ID, ACCOUNT_ID);
        inOrder.verify(taskBoardUpdateRequestConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(taskBoardOperationService).updateDueDate(updateTaskBoardDueDateVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_updating_due_date_without_board_access() {
        TaskBoardUpdateDueDateRequest request = new TaskBoardUpdateDueDateRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(TASK_BOARD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskBoardManager.updateDueDate(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardOperationService);
    }

    @Test
    void should_update_title_after_board_access_is_validated() {
        TaskBoardUpdateTitleRequest request = new TaskBoardUpdateTitleRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        request.setTitle("Renamed");
        UpdateTaskBoardTitleVo updateTaskBoardTitleVo = new UpdateTaskBoardTitleVo();
        when(taskBoardUpdateRequestConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(updateTaskBoardTitleVo);

        taskBoardManager.updateTitle(request);

        InOrder inOrder = Mockito.inOrder(taskBoardAccessValidator, taskBoardUpdateRequestConverter, taskBoardOperationService);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardAccess(TASK_BOARD_ID, ACCOUNT_ID);
        inOrder.verify(taskBoardUpdateRequestConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(taskBoardOperationService).updateTitle(updateTaskBoardTitleVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_updating_title_without_board_access() {
        TaskBoardUpdateTitleRequest request = new TaskBoardUpdateTitleRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardAccess(TASK_BOARD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskBoardManager.updateTitle(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardOperationService);
    }

    @Test
    void should_update_state_after_state_change_access_is_validated() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        request.setState(TaskBoardStateType.CLOSED);
        UpdateTaskBoardStateVo updateTaskBoardStateVo = new UpdateTaskBoardStateVo();
        when(taskBoardUpdateRequestConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(updateTaskBoardStateVo);

        taskBoardManager.updateState(request);

        InOrder inOrder = Mockito.inOrder(taskBoardAccessValidator, taskBoardUpdateRequestConverter, taskBoardOperationService);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(TASK_BOARD_ID, ACCOUNT_ID);
        inOrder.verify(taskBoardUpdateRequestConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(taskBoardOperationService).updateState(updateTaskBoardStateVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_updating_state_without_state_change_access() {
        TaskBoardUpdateStateRequest request = new TaskBoardUpdateStateRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(TASK_BOARD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskBoardManager.updateState(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskBoardOperationService);
    }

    @Test
    void should_update_color_when_color_is_six_hex_digits() {
        TaskBoardUpdateColorRequest request = colorRequest("FF6600");
        UpdateTaskBoardColorVo updateTaskBoardColorVo = new UpdateTaskBoardColorVo();
        when(taskBoardUpdateRequestConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(updateTaskBoardColorVo);

        taskBoardManager.updateColor(request);

        InOrder inOrder = Mockito.inOrder(taskBoardAccessValidator, colorValidator, taskBoardUpdateRequestConverter, taskBoardOperationService);
        inOrder.verify(taskBoardAccessValidator).validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(TASK_BOARD_ID, ACCOUNT_ID);
        inOrder.verify(colorValidator).validateHexColorIfPresent("FF6600");
        inOrder.verify(taskBoardUpdateRequestConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(taskBoardOperationService).updateColor(updateTaskBoardColorVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_updating_color_with_color_that_is_not_hex() {
        TaskBoardUpdateColorRequest request = colorRequest("GGGGGG");
        doThrow(new BusinessException(INVALID_COLOR_MESSAGE)).when(colorValidator).validateHexColorIfPresent("GGGGGG");

        assertThatThrownBy(() -> taskBoardManager.updateColor(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_COLOR_MESSAGE);

        verifyNoInteractions(taskBoardOperationService);
    }

    @Test
    void should_throw_exception_when_updating_color_without_state_change_access() {
        TaskBoardUpdateColorRequest request = colorRequest("FF6600");
        doThrow(new NoAccessException()).when(taskBoardAccessValidator).validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(TASK_BOARD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskBoardManager.updateColor(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(colorValidator, taskBoardOperationService);
    }

    private TaskBoardInitializeRequest initializeRequest(String color) {
        TaskBoardInitializeRequest request = new TaskBoardInitializeRequest();
        request.setWorkspaceId("workspace-1");
        request.setProjectId(PROJECT_ID);
        request.setTitle("Sprint");
        request.setColor(color);
        return request;
    }

    private TaskBoardUpdateColorRequest colorRequest(String color) {
        TaskBoardUpdateColorRequest request = new TaskBoardUpdateColorRequest();
        request.setTaskBoardId(TASK_BOARD_ID);
        request.setColor(color);
        return request;
    }
}
