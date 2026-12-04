package co.jinear.core.service.task;

import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskTeamVisibilityTypeAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskTeamVisibilityMaskService {

    private final TeamMemberRetrieveService teamMemberRetrieveService;
    private final TaskTeamVisibilityTypeAccessValidator taskTeamVisibilityTypeAccessValidator;

    public TaskDto maskRelationsHiddenFromAccount(String accountId, TaskDto taskDto) {
        log.info("Mask relations hidden from account has started. accountId: {}, taskId: {}", accountId, taskDto.getTaskId());
        Optional<TeamMemberDto> teamMembershipOfAccount = teamMemberRetrieveService.retrieveMembership(taskDto.getWorkspaceId(), taskDto.getTeamId(), accountId);
        teamMembershipOfAccount.ifPresentOrElse(
                teamMemberDto -> maskRelationsHiddenFromTeamMember(accountId, teamMemberDto, taskDto),
                () -> maskAllRelations(taskDto));
        return taskDto;
    }

    private void maskRelationsHiddenFromTeamMember(String accountId, TeamMemberDto teamMemberDto, TaskDto taskDto) {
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
        if (isVisibleToTeamMember(accountId, teamMemberDto, relation.getRelatedTask())) {
            return relation;
        }
        return relationWithOnlyIdAndType(relation);
    }

    private TaskRelationDto maskRelatedInIfTaskIsHidden(String accountId, TeamMemberDto teamMemberDto, TaskRelationDto relation) {
        if (isVisibleToTeamMember(accountId, teamMemberDto, relation.getTask())) {
            return relation;
        }
        return relationWithOnlyIdAndType(relation);
    }

    private boolean isVisibleToTeamMember(String accountId, TeamMemberDto teamMemberDto, RelatedTaskDto relatedTaskDto) {
        Optional<RelatedTaskDto> relatedTask = Optional.ofNullable(relatedTaskDto);
        String relatedTaskOwnerId = relatedTask.map(RelatedTaskDto::getOwnerId).orElse(null);
        String relatedTaskAssignedTo = relatedTask.map(RelatedTaskDto::getAssignedTo).orElse(null);
        return taskTeamVisibilityTypeAccessValidator.hasTaskAccess(accountId, teamMemberDto, relatedTaskOwnerId, relatedTaskAssignedTo);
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
