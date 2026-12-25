package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskRelationInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.request.task.TaskRelationInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskRelationResponse;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.relation.TaskRelationInitializeService;
import co.jinear.core.service.task.relation.TaskRelationRemovalService;
import co.jinear.core.service.task.relation.TaskRelationRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRelationManager {

    private final TaskRelationInitializeService taskRelationInitializeService;
    private final TaskAccessValidator validateTaskAccess;
    private final SessionInfoService sessionInfoService;
    private final TaskRelationInitializeVoConverter taskRelationInitializeVoConverter;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskRelationRetrieveService taskRelationRetrieveService;
    private final TaskRelationRemovalService taskRelationRemovalService;

    public TaskRelationResponse initializeTaskRelation(TaskRelationInitializeRequest taskRelationInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateRequest(taskRelationInitializeRequest);
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskRelationInitializeRequest.getTaskId());
        validateTaskAccess.validateTaskAccess(currentAccountId, taskDto);
        TaskDto relatedTaskDto = taskRetrieveService.retrievePlain(taskRelationInitializeRequest.getRelatedTaskId());
        validateTaskAccess.validateTaskAccess(currentAccountId, relatedTaskDto);
        validateTasksSameProjectAndWorkspace(relatedTaskDto, taskDto);

        TaskRelationInitializeVo taskRelationInitializeVo = taskRelationInitializeVoConverter.map(taskRelationInitializeRequest, currentAccountId, currentAccountSessionId, taskDto);
        TaskRelationDto taskRelationDto = taskRelationInitializeService.initializeTaskRelation(taskRelationInitializeVo);
        return mapResponse(taskRelationDto);
    }

    public BaseResponse deleteTaskRelation(String relationId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        log.info("Relation removal requested. accountId: {}, relationId: {}", currentAccountId, relationId);
        TaskRelationDto taskRelationDto = taskRelationRetrieveService.retrieveTaskRelation(relationId);
        validateTaskAccess.validateTaskAccess(currentAccountId, taskRelationDto.getTaskId());
        taskRelationRemovalService.removeTaskRelation(relationId, currentAccountId, currentAccountSessionId);
        return new BaseResponse();
    }

    private void validateTasksSameProjectAndWorkspace(TaskDto relatedTaskDto, TaskDto taskDto) {
        if (!Objects.equals(relatedTaskDto.getProjectId(), taskDto.getProjectId()) || !Objects.equals(relatedTaskDto.getWorkspaceId(), taskDto.getWorkspaceId())) {
            throw new BusinessException();
        }
    }

    private void validateRequest(TaskRelationInitializeRequest taskRelationInitializeRequest) {
        if (taskRelationInitializeRequest.getTaskId().equals(taskRelationInitializeRequest.getRelatedTaskId())) {
            throw new BusinessException("task.init-relation.cannot-relate-self");
        }
    }

    private TaskRelationResponse mapResponse(TaskRelationDto taskRelationDto) {
        TaskRelationResponse taskRelationResponse = new TaskRelationResponse();
        taskRelationResponse.setTaskRelationDto(taskRelationDto);
        return taskRelationResponse;
    }
}
