package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskBoardInitializeRequestConverter;
import co.jinear.core.converter.task.TaskBoardUpdateRequestConverter;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.request.task.*;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskBoardResponse;
import co.jinear.core.model.vo.task.*;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.board.TaskBoardOperationService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskBoardManager {

    private final TaskBoardOperationService taskBoardOperationService;
    private final TaskBoardAccessValidator taskBoardAccessValidator;
    private final SessionInfoService sessionInfoService;
    private final ProjectAccessValidator projectAccessValidator;
    private final ColorValidator colorValidator;
    private final TaskBoardInitializeRequestConverter taskBoardInitializeRequestConverter;
    private final TaskBoardUpdateRequestConverter taskBoardUpdateRequestConverter;

    public TaskBoardResponse initializeTaskBoard(TaskBoardInitializeRequest taskBoardInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAccess(currentAccountId, taskBoardInitializeRequest.getProjectId());
        colorValidator.validateHexColorIfPresent(taskBoardInitializeRequest.getColor());
        log.info("Initialize task board has started. currentAccountId: {}", currentAccountId);
        InitializeTaskBoardVo initializeTaskBoardVo = taskBoardInitializeRequestConverter.convert(taskBoardInitializeRequest, currentAccountId, currentAccountSessionId);
        TaskBoardDto taskBoardDto = taskBoardOperationService.initializeTaskBoard(initializeTaskBoardVo);
        return mapResponse(taskBoardDto);
    }

    public BaseResponse updateDueDate(TaskBoardUpdateDueDateRequest taskBoardInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateHasTaskBoardAccess(taskBoardInitializeRequest, currentAccountId);
        log.info("Update task board date has started. currentAccountId: {}", currentAccountId);
        UpdateTaskBoardDueDateVo updateTaskBoardDueDateVo = taskBoardUpdateRequestConverter.convert(taskBoardInitializeRequest, currentAccountId, currentAccountSessionId);
        taskBoardOperationService.updateDueDate(updateTaskBoardDueDateVo);
        return new BaseResponse();
    }

    public BaseResponse updateTitle(TaskBoardUpdateTitleRequest taskBoardUpdateTitleRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateHasTaskBoardAccess(taskBoardUpdateTitleRequest, currentAccountId);
        log.info("Update task board title has started. currentAccountId: {}", currentAccountId);
        UpdateTaskBoardTitleVo updateTaskBoardTitleVo = taskBoardUpdateRequestConverter.convert(taskBoardUpdateTitleRequest, currentAccountId, currentAccountSessionId);
        taskBoardOperationService.updateTitle(updateTaskBoardTitleVo);
        return new BaseResponse();
    }

    public BaseResponse updateState(TaskBoardUpdateStateRequest taskBoardUpdateStateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateHasTaskBoardStateChangeAccess(taskBoardUpdateStateRequest, currentAccountId);
        log.info("Update task board state has started. currentAccountId: {}", currentAccountId);
        UpdateTaskBoardStateVo updateTaskBoardStateVo = taskBoardUpdateRequestConverter.convert(taskBoardUpdateStateRequest, currentAccountId, currentAccountSessionId);
        taskBoardOperationService.updateState(updateTaskBoardStateVo);
        return new BaseResponse();
    }

    public BaseResponse updateColor(TaskBoardUpdateColorRequest taskBoardUpdateColorRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateHasTaskBoardStateChangeAccess(taskBoardUpdateColorRequest, currentAccountId);
        colorValidator.validateHexColorIfPresent(taskBoardUpdateColorRequest.getColor());
        log.info("Update task board color has started. currentAccountId: {}", currentAccountId);
        UpdateTaskBoardColorVo updateTaskBoardColorVo = taskBoardUpdateRequestConverter.convert(taskBoardUpdateColorRequest, currentAccountId, currentAccountSessionId);
        taskBoardOperationService.updateColor(updateTaskBoardColorVo);
        return new BaseResponse();
    }

    private void validateHasTaskBoardAccess(TaskBoardUpdateRequest request, String currentAccountId) {
        taskBoardAccessValidator.validateHasTaskBoardAccess(request.getTaskBoardId(), currentAccountId);
    }

    private void validateHasTaskBoardStateChangeAccess(TaskBoardUpdateRequest request, String currentAccountId) {
        taskBoardAccessValidator.validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(request.getTaskBoardId(), currentAccountId);
    }

    private TaskBoardResponse mapResponse(TaskBoardDto taskBoardDto) {
        TaskBoardResponse taskBoardResponse = new TaskBoardResponse();
        taskBoardResponse.setTaskBoardDto(taskBoardDto);
        return taskBoardResponse;
    }
}
