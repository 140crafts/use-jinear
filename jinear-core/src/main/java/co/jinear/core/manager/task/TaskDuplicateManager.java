package co.jinear.core.manager.task;

import co.jinear.core.converter.task.TaskDuplicateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.TaskDuplicateVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskDuplicateManager {

    private final SessionInfoService sessionInfoService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskAccessValidator taskAccessValidator;
    private final ProjectRetrieveService projectRetrieveService;
    private final TopicRetrieveService topicRetrieveService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    private final TaskDuplicateVoConverter taskDuplicateVoConverter;
    private final TaskInitializeService taskInitializeService;
    private final TaskActivityService taskActivityService;

    public TaskResponse duplicateTask(String taskId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskDto sourceTask = taskRetrieveService.retrieve(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, sourceTask);
        validateProjectIsActive(sourceTask);
        log.info("Duplicate task has started. taskId: {}, currentAccountId: {}", taskId, currentAccountId);
        TaskDuplicateVo taskDuplicateVo = buildTaskDuplicateVo(sourceTask, currentAccountId, currentAccountSessionId);
        TaskInitializeVo taskInitializeVo = taskDuplicateVoConverter.map(taskDuplicateVo);
        String duplicatedTaskId = taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo);
        TaskDto duplicatedTask = taskRetrieveService.retrieve(duplicatedTaskId);
        taskActivityService.initializeNewTaskActivity(currentAccountId, currentAccountSessionId, duplicatedTask);
        return mapResponseWithRelationsHiddenFromAccountMasked(currentAccountId, duplicatedTask);
    }

    private void validateProjectIsActive(TaskDto sourceTask) {
        boolean existsAndActive = projectRetrieveService.checkProjectExistenceWithState(sourceTask.getWorkspaceId(), sourceTask.getProjectId(), ProjectStateType.ACTIVE);
        if (Boolean.FALSE.equals(existsAndActive)) {
            throw new BusinessException();
        }
    }

    private TaskDuplicateVo buildTaskDuplicateVo(TaskDto sourceTask, String currentAccountId, String currentAccountSessionId) {
        TaskDuplicateVo taskDuplicateVo = new TaskDuplicateVo();
        taskDuplicateVo.setSourceTask(sourceTask);
        taskDuplicateVo.setPerformedBy(currentAccountId);
        taskDuplicateVo.setPerformedBySessionId(currentAccountSessionId);
        taskDuplicateVo.setActiveTopicId(retrieveActiveTopicIdOrNull(sourceTask));
        taskDuplicateVo.setVisibleParentTaskId(retrieveParentTaskIdVisibleToAccountOrNull(sourceTask, currentAccountId));
        taskDuplicateVo.setAccountIdsWithProjectAccess(retrieveAccountIdsOfTaskWithProjectAccess(sourceTask));
        taskDuplicateVo.setActiveCustomFields(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(sourceTask.getWorkspaceId(), sourceTask.getProjectId()));
        return taskDuplicateVo;
    }

    private String retrieveActiveTopicIdOrNull(TaskDto sourceTask) {
        return Optional.ofNullable(sourceTask.getTopicId())
                .flatMap(topicRetrieveService::retrieveOptional)
                .map(TopicDto::getTopicId)
                .orElse(null);
    }

    private String retrieveParentTaskIdVisibleToAccountOrNull(TaskDto sourceTask, String currentAccountId) {
        TaskDto sourceTaskWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(currentAccountId, sourceTask);
        return Optional.ofNullable(sourceTaskWithHiddenRelationsMasked.getRelations())
                .stream()
                .flatMap(Collection::stream)
                .filter(taskRelationDto -> TaskRelationType.SUBTASK.equals(taskRelationDto.getRelationType()))
                .map(TaskRelationDto::getRelatedTaskId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private Set<String> retrieveAccountIdsOfTaskWithProjectAccess(TaskDto sourceTask) {
        return Stream.of(Stream.ofNullable(sourceTask.getAssignedTo()), streamCollaboratorIds(sourceTask), streamMemberFieldAccountIds(sourceTask))
                .flatMap(accountIds -> accountIds)
                .distinct()
                .filter(accountId -> workspaceValidator.isAccountWorkspaceMember(accountId, sourceTask.getWorkspaceId()))
                .filter(accountId -> projectAccessValidator.isAccountProjectMember(accountId, sourceTask.getProjectId()))
                .collect(Collectors.toSet());
    }

    private Stream<String> streamCollaboratorIds(TaskDto sourceTask) {
        return Stream.ofNullable(sourceTask.getTaskCollaborators())
                .flatMap(Collection::stream)
                .map(TaskCollaboratorDto::getAccountId);
    }

    private Stream<String> streamMemberFieldAccountIds(TaskDto sourceTask) {
        return Stream.ofNullable(sourceTask.getCustomFieldsWithValues())
                .flatMap(Collection::stream)
                .map(TaskCustomFieldWithValuesDto::getValues)
                .flatMap(Collection::stream)
                .map(TaskCustomFieldValueDto::getAccountId)
                .filter(Objects::nonNull);
    }

    private TaskResponse mapResponseWithRelationsHiddenFromAccountMasked(String accountId, TaskDto taskDto) {
        TaskDto taskWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(accountId, taskDto);
        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setTaskDto(taskWithHiddenRelationsMasked);
        return taskResponse;
    }
}
