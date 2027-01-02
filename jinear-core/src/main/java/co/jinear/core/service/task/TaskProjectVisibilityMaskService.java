package co.jinear.core.service.task;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.validator.task.TaskProjectVisibilityTypeAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskProjectVisibilityMaskService {

    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TaskProjectVisibilityTypeAccessValidator taskProjectVisibilityTypeAccessValidator;

    public TaskDto maskRelationsHiddenFromAccount(String accountId, TaskDto taskDto) {
        log.info("Mask relations hidden from account has started. accountId: {}, taskId: {}", accountId, taskDto.getTaskId());
        List<ProjectMemberDto> projectMembershipOfAccountOrEmptyList = projectMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getProjectId(), accountId)
                .stream()
                .toList();
        maskRelationsHiddenFromProjectMembershipsInEachTask(accountId, projectMembershipOfAccountOrEmptyList, List.of(taskDto));
        return taskDto;
    }

    public List<TaskDto> maskRelationsHiddenFromAccountInEachTask(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, List<TaskDto> taskDtos) {
        log.info("Mask relations hidden from account in each task has started. accountId: {}, taskCount: {}", accountId, taskDtos.size());
        maskRelationsHiddenFromProjectMembershipsInEachTask(accountId, projectMembershipsOfAccount, taskDtos);
        return taskDtos;
    }

    public List<TaskDto> maskRelationsHiddenFromAccountInEachTask(String accountId, List<TaskDto> taskDtos) {
        log.info("Mask relations hidden from account in each task with the memberships retrieved has started. accountId: {}, taskCount: {}", accountId, taskDtos.size());
        List<ProjectMemberDto> projectMembershipsOfAccountInProjectsOfTasks = retrieveProjectMembershipsOfAccountInProjectsOfTasks(accountId, taskDtos);
        maskRelationsHiddenFromProjectMembershipsInEachTask(accountId, projectMembershipsOfAccountInProjectsOfTasks, taskDtos);
        return taskDtos;
    }

    private List<ProjectMemberDto> retrieveProjectMembershipsOfAccountInProjectsOfTasks(String accountId, List<TaskDto> taskDtos) {
        Map<String, Set<String>> projectIdsOfTasksByWorkspaceId = taskDtos.stream()
                .collect(Collectors.groupingBy(TaskDto::getWorkspaceId, Collectors.mapping(TaskDto::getProjectId, Collectors.toSet())));
        return projectIdsOfTasksByWorkspaceId.entrySet()
                .stream()
                .map(workspaceIdAndProjectIds -> retrieveProjectMembershipsOfAccountInWorkspace(accountId, workspaceIdAndProjectIds.getKey(), workspaceIdAndProjectIds.getValue()))
                .flatMap(List::stream)
                .toList();
    }

    private List<ProjectMemberDto> retrieveProjectMembershipsOfAccountInWorkspace(String accountId, String workspaceId, Set<String> projectIds) {
        return projectMemberRetrieveService.retrieveMemberships(workspaceId, accountId, List.copyOf(projectIds));
    }

    public List<WorkspaceActivityDto> maskRelationsHiddenFromAccountInEachActivity(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, List<WorkspaceActivityDto> workspaceActivityDtos) {
        log.info("Mask relations hidden from account in each activity has started. accountId: {}, activityCount: {}", accountId, workspaceActivityDtos.size());
        Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId = mapProjectMembershipsByProjectId(projectMembershipsOfAccount);
        workspaceActivityDtos.forEach(workspaceActivityDto -> maskRelationsHiddenFromProjectMembershipsInActivity(accountId, projectMembershipOfAccountByProjectId, workspaceActivityDto));
        return workspaceActivityDtos;
    }

    private void maskRelationsHiddenFromProjectMembershipsInActivity(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, WorkspaceActivityDto workspaceActivityDto) {
        Optional.ofNullable(workspaceActivityDto.getRelatedTask())
                .ifPresent(relatedTask -> maskRelationsHiddenFromProjectMembershipInProjectOfTask(accountId, projectMembershipOfAccountByProjectId, relatedTask));
        Optional.ofNullable(workspaceActivityDto.getOldTaskRelationDto())
                .ifPresent(oldRelation -> maskTasksHiddenFromProjectMembershipsInRelation(accountId, projectMembershipOfAccountByProjectId, oldRelation));
        Optional.ofNullable(workspaceActivityDto.getNewTaskRelationDto())
                .ifPresent(newRelation -> maskTasksHiddenFromProjectMembershipsInRelation(accountId, projectMembershipOfAccountByProjectId, newRelation));
    }

    private void maskTasksHiddenFromProjectMembershipsInRelation(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, TaskRelationDto relation) {
        maskTaskOfRelationIfHidden(accountId, projectMembershipOfAccountByProjectId, relation);
        maskRelatedTaskOfRelationIfHidden(accountId, projectMembershipOfAccountByProjectId, relation);
    }

    private void maskTaskOfRelationIfHidden(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, TaskRelationDto relation) {
        if (isHiddenFromProjectMemberships(accountId, projectMembershipOfAccountByProjectId, relation.getTask())) {
            relation.setTaskId(null);
            relation.setTask(null);
        }
    }

    private void maskRelatedTaskOfRelationIfHidden(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, TaskRelationDto relation) {
        if (isHiddenFromProjectMemberships(accountId, projectMembershipOfAccountByProjectId, relation.getRelatedTask())) {
            relation.setRelatedTaskId(null);
            relation.setRelatedTask(null);
        }
    }

    private boolean isHiddenFromProjectMemberships(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, RelatedTaskDto relatedTaskDto) {
        Optional<ProjectMemberDto> projectMembershipOfAccountInProjectOfTask = Optional.ofNullable(relatedTaskDto)
                .map(RelatedTaskDto::getProjectId)
                .map(projectMembershipOfAccountByProjectId::get);
        return projectMembershipOfAccountInProjectOfTask
                .map(projectMemberDto -> !isVisibleToProjectMember(accountId, projectMemberDto, relatedTaskDto))
                .orElse(true);
    }

    private void maskRelationsHiddenFromProjectMembershipsInEachTask(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, List<TaskDto> taskDtos) {
        Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId = mapProjectMembershipsByProjectId(projectMembershipsOfAccount);
        taskDtos.forEach(taskDto -> maskRelationsHiddenFromProjectMembershipInProjectOfTask(accountId, projectMembershipOfAccountByProjectId, taskDto));
    }

    private Map<String, ProjectMemberDto> mapProjectMembershipsByProjectId(List<ProjectMemberDto> projectMemberships) {
        return projectMemberships.stream()
                .collect(Collectors.toMap(ProjectMemberDto::getProjectId, Function.identity()));
    }

    private void maskRelationsHiddenFromProjectMembershipInProjectOfTask(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, TaskDto taskDto) {
        maskSourceOfDuplicatedTaskIfHidden(accountId, projectMembershipOfAccountByProjectId, taskDto);
        Optional<ProjectMemberDto> projectMembershipOfAccountInProjectOfTask = Optional.ofNullable(projectMembershipOfAccountByProjectId.get(taskDto.getProjectId()));
        projectMembershipOfAccountInProjectOfTask.ifPresentOrElse(
                projectMemberDto -> maskRelationsHiddenFromProjectMember(accountId, projectMemberDto, taskDto),
                () -> maskAllRelations(taskDto));
    }

    private void maskSourceOfDuplicatedTaskIfHidden(String accountId, Map<String, ProjectMemberDto> projectMembershipOfAccountByProjectId, TaskDto taskDto) {
        if (isHiddenFromProjectMemberships(accountId, projectMembershipOfAccountByProjectId, taskDto.getDuplicatedFromTask())) {
            taskDto.setDuplicatedFromTask(null);
        }
    }

    private void maskRelationsHiddenFromProjectMember(String accountId, ProjectMemberDto projectMemberDto, TaskDto taskDto) {
        Set<TaskRelationDto> relationsWithHiddenTasksMasked = relationsOrEmpty(taskDto.getRelations())
                .stream()
                .map(relation -> maskRelationIfRelatedTaskIsHidden(accountId, projectMemberDto, relation))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<TaskRelationDto> relatedInWithHiddenTasksMasked = relationsOrEmpty(taskDto.getRelatedIn())
                .stream()
                .map(relation -> maskRelatedInIfTaskIsHidden(accountId, projectMemberDto, relation))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        taskDto.setRelations(relationsWithHiddenTasksMasked);
        taskDto.setRelatedIn(relatedInWithHiddenTasksMasked);
    }

    private void maskAllRelations(TaskDto taskDto) {
        Set<TaskRelationDto> allRelationsMasked = relationsOrEmpty(taskDto.getRelations())
                .stream()
                .map(this::relationWithOnlyIdAndType)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<TaskRelationDto> allRelatedInMasked = relationsOrEmpty(taskDto.getRelatedIn())
                .stream()
                .map(this::relationWithOnlyIdAndType)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        taskDto.setRelations(allRelationsMasked);
        taskDto.setRelatedIn(allRelatedInMasked);
    }

    private TaskRelationDto maskRelationIfRelatedTaskIsHidden(String accountId, ProjectMemberDto projectMemberDto, TaskRelationDto relation) {
        if (isVisibleToProjectMember(accountId, projectMemberDto, relation.getRelatedTask())) {
            return relation;
        }
        return relationWithOnlyIdAndType(relation);
    }

    private TaskRelationDto maskRelatedInIfTaskIsHidden(String accountId, ProjectMemberDto projectMemberDto, TaskRelationDto relation) {
        if (isVisibleToProjectMember(accountId, projectMemberDto, relation.getTask())) {
            return relation;
        }
        return relationWithOnlyIdAndType(relation);
    }

    private boolean isVisibleToProjectMember(String accountId, ProjectMemberDto projectMemberDto, RelatedTaskDto relatedTaskDto) {
        Optional<RelatedTaskDto> relatedTask = Optional.ofNullable(relatedTaskDto);
        String relatedTaskOwnerId = relatedTask.map(RelatedTaskDto::getOwnerId).orElse(null);
        String relatedTaskAssignedTo = relatedTask.map(RelatedTaskDto::getAssignedTo).orElse(null);
        return taskProjectVisibilityTypeAccessValidator.hasTaskAccess(accountId, projectMemberDto, relatedTaskOwnerId, relatedTaskAssignedTo);
    }

    private TaskRelationDto relationWithOnlyIdAndType(TaskRelationDto relation) {
        TaskRelationDto relationWithOnlyIdAndType = new TaskRelationDto();
        relationWithOnlyIdAndType.setTaskRelationId(relation.getTaskRelationId());
        relationWithOnlyIdAndType.setRelationType(relation.getRelationType());
        return relationWithOnlyIdAndType;
    }

    private Set<TaskRelationDto> relationsOrEmpty(Set<TaskRelationDto> relations) {
        return Optional.ofNullable(relations).orElseGet(Set::of);
    }
}
