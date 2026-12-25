package co.jinear.core.service.task;

import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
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
        List<TeamMemberDto> teamMembershipOfAccountOrEmptyList = projectMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getTeamId(), accountId)
                .stream()
                .toList();
        maskRelationsHiddenFromProjectMembershipsInEachTask(accountId, teamMembershipOfAccountOrEmptyList, List.of(taskDto));
        return taskDto;
    }

    public List<TaskDto> maskRelationsHiddenFromAccountInEachTask(String accountId, List<TeamMemberDto> teamMembershipsOfAccount, List<TaskDto> taskDtos) {
        log.info("Mask relations hidden from account in each task has started. accountId: {}, taskCount: {}", accountId, taskDtos.size());
        maskRelationsHiddenFromProjectMembershipsInEachTask(accountId, teamMembershipsOfAccount, taskDtos);
        return taskDtos;
    }

    public List<TaskDto> maskRelationsHiddenFromAccountInEachTask(String accountId, List<TaskDto> taskDtos) {
        log.info("Mask relations hidden from account in each task with the memberships retrieved has started. accountId: {}, taskCount: {}", accountId, taskDtos.size());
        List<TeamMemberDto> teamMembershipsOfAccountInTeamsOfTasks = retrieveProjectMembershipsOfAccountInProjectsOfTasks(accountId, taskDtos);
        maskRelationsHiddenFromProjectMembershipsInEachTask(accountId, teamMembershipsOfAccountInTeamsOfTasks, taskDtos);
        return taskDtos;
    }

    private List<TeamMemberDto> retrieveProjectMembershipsOfAccountInProjectsOfTasks(String accountId, List<TaskDto> taskDtos) {
        Map<String, Set<String>> teamIdsOfTasksByWorkspaceId = taskDtos.stream()
                .collect(Collectors.groupingBy(TaskDto::getWorkspaceId, Collectors.mapping(TaskDto::getTeamId, Collectors.toSet())));
        return teamIdsOfTasksByWorkspaceId.entrySet()
                .stream()
                .map(workspaceIdAndTeamIds -> retrieveProjectMembershipsOfAccountInWorkspace(accountId, workspaceIdAndTeamIds.getKey(), workspaceIdAndTeamIds.getValue()))
                .flatMap(List::stream)
                .toList();
    }

    private List<TeamMemberDto> retrieveProjectMembershipsOfAccountInWorkspace(String accountId, String workspaceId, Set<String> teamIds) {
        return projectMemberRetrieveService.retrieveMemberships(workspaceId, accountId, List.copyOf(teamIds));
    }

    public List<WorkspaceActivityDto> maskRelationsHiddenFromAccountInEachActivity(String accountId, List<TeamMemberDto> teamMembershipsOfAccount, List<WorkspaceActivityDto> workspaceActivityDtos) {
        log.info("Mask relations hidden from account in each activity has started. accountId: {}, activityCount: {}", accountId, workspaceActivityDtos.size());
        Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId = mapProjectMembershipsByProjectId(teamMembershipsOfAccount);
        workspaceActivityDtos.forEach(workspaceActivityDto -> maskRelationsHiddenFromProjectMembershipsInActivity(accountId, teamMembershipOfAccountByTeamId, workspaceActivityDto));
        return workspaceActivityDtos;
    }

    private void maskRelationsHiddenFromProjectMembershipsInActivity(String accountId, Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId, WorkspaceActivityDto workspaceActivityDto) {
        Optional.ofNullable(workspaceActivityDto.getRelatedTask())
                .ifPresent(relatedTask -> maskRelationsHiddenFromProjectMembershipInProjectOfTask(accountId, teamMembershipOfAccountByTeamId, relatedTask));
        Optional.ofNullable(workspaceActivityDto.getOldTaskRelationDto())
                .ifPresent(oldRelation -> maskTasksHiddenFromProjectMembershipsInRelation(accountId, teamMembershipOfAccountByTeamId, oldRelation));
        Optional.ofNullable(workspaceActivityDto.getNewTaskRelationDto())
                .ifPresent(newRelation -> maskTasksHiddenFromProjectMembershipsInRelation(accountId, teamMembershipOfAccountByTeamId, newRelation));
    }

    private void maskTasksHiddenFromProjectMembershipsInRelation(String accountId, Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId, TaskRelationDto relation) {
        maskTaskOfRelationIfHidden(accountId, teamMembershipOfAccountByTeamId, relation);
        maskRelatedTaskOfRelationIfHidden(accountId, teamMembershipOfAccountByTeamId, relation);
    }

    private void maskTaskOfRelationIfHidden(String accountId, Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId, TaskRelationDto relation) {
        if (isHiddenFromProjectMemberships(accountId, teamMembershipOfAccountByTeamId, relation.getTask())) {
            relation.setTaskId(null);
            relation.setTask(null);
        }
    }

    private void maskRelatedTaskOfRelationIfHidden(String accountId, Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId, TaskRelationDto relation) {
        if (isHiddenFromProjectMemberships(accountId, teamMembershipOfAccountByTeamId, relation.getRelatedTask())) {
            relation.setRelatedTaskId(null);
            relation.setRelatedTask(null);
        }
    }

    private boolean isHiddenFromProjectMemberships(String accountId, Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId, RelatedTaskDto relatedTaskDto) {
        Optional<TeamMemberDto> teamMembershipOfAccountInTeamOfTask = Optional.ofNullable(relatedTaskDto)
                .map(RelatedTaskDto::getTeamId)
                .map(teamMembershipOfAccountByTeamId::get);
        return teamMembershipOfAccountInTeamOfTask
                .map(teamMemberDto -> !isVisibleToProjectMember(accountId, teamMemberDto, relatedTaskDto))
                .orElse(true);
    }

    private void maskRelationsHiddenFromProjectMembershipsInEachTask(String accountId, List<TeamMemberDto> teamMembershipsOfAccount, List<TaskDto> taskDtos) {
        Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId = mapProjectMembershipsByProjectId(teamMembershipsOfAccount);
        taskDtos.forEach(taskDto -> maskRelationsHiddenFromProjectMembershipInProjectOfTask(accountId, teamMembershipOfAccountByTeamId, taskDto));
    }

    private Map<String, TeamMemberDto> mapProjectMembershipsByProjectId(List<TeamMemberDto> teamMemberships) {
        return teamMemberships.stream()
                .collect(Collectors.toMap(TeamMemberDto::getTeamId, Function.identity()));
    }

    private void maskRelationsHiddenFromProjectMembershipInProjectOfTask(String accountId, Map<String, TeamMemberDto> teamMembershipOfAccountByTeamId, TaskDto taskDto) {
        Optional<TeamMemberDto> teamMembershipOfAccountInTeamOfTask = Optional.ofNullable(teamMembershipOfAccountByTeamId.get(taskDto.getTeamId()));
        teamMembershipOfAccountInTeamOfTask.ifPresentOrElse(
                teamMemberDto -> maskRelationsHiddenFromProjectMember(accountId, teamMemberDto, taskDto),
                () -> maskAllRelations(taskDto));
    }

    private void maskRelationsHiddenFromProjectMember(String accountId, TeamMemberDto teamMemberDto, TaskDto taskDto) {
        Set<TaskRelationDto> relationsWithHiddenTasksMasked = relationsOrEmpty(taskDto.getRelations())
                .stream()
                .map(relation -> maskRelationIfRelatedTaskIsHidden(accountId, teamMemberDto, relation))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<TaskRelationDto> relatedInWithHiddenTasksMasked = relationsOrEmpty(taskDto.getRelatedIn())
                .stream()
                .map(relation -> maskRelatedInIfTaskIsHidden(accountId, teamMemberDto, relation))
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

    private TaskRelationDto maskRelationIfRelatedTaskIsHidden(String accountId, TeamMemberDto teamMemberDto, TaskRelationDto relation) {
        if (isVisibleToProjectMember(accountId, teamMemberDto, relation.getRelatedTask())) {
            return relation;
        }
        return relationWithOnlyIdAndType(relation);
    }

    private TaskRelationDto maskRelatedInIfTaskIsHidden(String accountId, TeamMemberDto teamMemberDto, TaskRelationDto relation) {
        if (isVisibleToProjectMember(accountId, teamMemberDto, relation.getTask())) {
            return relation;
        }
        return relationWithOnlyIdAndType(relation);
    }

    private boolean isVisibleToProjectMember(String accountId, TeamMemberDto teamMemberDto, RelatedTaskDto relatedTaskDto) {
        Optional<RelatedTaskDto> relatedTask = Optional.ofNullable(relatedTaskDto);
        String relatedTaskOwnerId = relatedTask.map(RelatedTaskDto::getOwnerId).orElse(null);
        String relatedTaskAssignedTo = relatedTask.map(RelatedTaskDto::getAssignedTo).orElse(null);
        return taskProjectVisibilityTypeAccessValidator.hasTaskAccess(accountId, teamMemberDto, relatedTaskOwnerId, relatedTaskAssignedTo);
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
