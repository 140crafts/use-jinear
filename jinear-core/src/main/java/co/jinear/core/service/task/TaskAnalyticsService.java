package co.jinear.core.service.task;

import co.jinear.core.model.dto.task.TaskAnalyticNumbersDto;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.task.TaskCountByWorkflowStatusGroupVo;
import co.jinear.core.repository.TaskAnalyticsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static co.jinear.core.system.NormalizeHelper.COMMA_SEPARATOR;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskAnalyticsService {

    private final Long SIGHT = 3L;
    private final List<ProjectWorkflowStateGroup> UNDONE_STATES = List.of(ProjectWorkflowStateGroup.BACKLOG, ProjectWorkflowStateGroup.NOT_STARTED, ProjectWorkflowStateGroup.STARTED);
    private final List<ProjectWorkflowStateGroup> CLOSED_STATES = List.of(ProjectWorkflowStateGroup.COMPLETED, ProjectWorkflowStateGroup.CANCELLED);

    private final TaskAnalyticsRepository taskAnalyticsRepository;

    public Long countAllByTeamId(String teamId) {
        log.info("Count all by project id has started for teamId: {}", teamId);
        Long count = taskAnalyticsRepository.countAllByTeamId(teamId);
        log.info("Found [{}] tasks with teamId: {}", count, teamId);
        return count;
    }

    public Long retrieveMaxProjectTagNo(String teamId) {
        log.info("Retrieve max project tag no has started for teamId: {}", teamId);
        Long max = taskAnalyticsRepository.getMaxTeamTagNo(teamId).orElse(0L);
        log.info("Retrieve max project tag no has completed: max: {}, teamId: {}", max, teamId);
        return max;
    }

    public TaskAnalyticNumbersDto retrieveNumbers(String workspaceId, String teamId, ZonedDateTime relativeDate) {
        log.info("Retrieve numbers has started. workspaceId: {}, teamId: {}, relativeDate: {}", workspaceId, teamId, relativeDate);
        Long missedDeadlineCount = countTasksBeforeDateWithStatus(workspaceId, teamId, UNDONE_STATES, relativeDate);
        Long deadlineComingUpCount = countTasksWithinDateWithStatus(workspaceId, teamId, UNDONE_STATES, relativeDate, relativeDate.plusDays(SIGHT));
        Long totalOpenTaskCount = countTasksWithStatus(workspaceId, teamId, UNDONE_STATES);
        Long totalClosedTaskCount = countTasksWithStatus(workspaceId, teamId, CLOSED_STATES);
        Long totalTaskCount = countTasksWithStatus(workspaceId, teamId, Arrays.stream(ProjectWorkflowStateGroup.values()).toList());
        Map<ProjectWorkflowStateGroup, Long> statusCounts = countTasksByWorkflowStatusGroups(workspaceId, teamId);
        return mapNumbersVo(missedDeadlineCount, deadlineComingUpCount, totalOpenTaskCount, totalClosedTaskCount, totalTaskCount, statusCounts);
    }

    private Long countTasksBeforeDateWithStatus(String workspaceId, String teamId, List<ProjectWorkflowStateGroup> projectWorkflowStateGroup, ZonedDateTime beforeDate) {
        log.info("Count tasks before date with status has started. workspaceId: {}, teamId: {}, projectWorkflowStateGroupList: {}, beforeDate: {}", workspaceId, teamId, StringUtils.join(projectWorkflowStateGroup, COMMA_SEPARATOR), beforeDate);
        return taskAnalyticsRepository.countTasksBeforeDateWithStatus(workspaceId, teamId, projectWorkflowStateGroup, beforeDate);
    }

    private Long countTasksWithinDateWithStatus(String workspaceId, String teamId, List<ProjectWorkflowStateGroup> projectWorkflowStateGroup, ZonedDateTime relativeDateStart, ZonedDateTime relativeDateEnd) {
        log.info("Count tasks within date with status has started. workspaceId: {}, teamId: {}, projectWorkflowStateGroupList: {}, relativeDateStart: {}, relativeDateEnd: {}", workspaceId, teamId, StringUtils.join(projectWorkflowStateGroup, COMMA_SEPARATOR), relativeDateStart, relativeDateEnd);
        return taskAnalyticsRepository.countTasksWithinDateWithStatus(workspaceId, teamId, projectWorkflowStateGroup, relativeDateStart, relativeDateEnd);
    }

    private Long countTasksWithStatus(String workspaceId, String teamId, List<ProjectWorkflowStateGroup> workflowStateGroups) {
        log.info("Count tasks with status has started. workspaceId: {}, teamId: {}, projectWorkflowStateGroupList: {}", workspaceId, teamId, StringUtils.join(workflowStateGroups, COMMA_SEPARATOR));
        return taskAnalyticsRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNull(workspaceId, teamId, workflowStateGroups);
    }

    private Map<ProjectWorkflowStateGroup, Long> countTasksByWorkflowStatusGroups(String workspaceId, String teamId) {
        log.info("Count tasks by workflow status groups has started. workspaceId: {}, teamId: {}", workspaceId, teamId);
        List<TaskCountByWorkflowStatusGroupVo> taskCountByWorkflowStatusGroupVos = taskAnalyticsRepository.countTasksByWorkflowStatusGroups(workspaceId, teamId);
        Map<ProjectWorkflowStateGroup, Long> statusCounts = new EnumMap<>(ProjectWorkflowStateGroup.class);
        taskCountByWorkflowStatusGroupVos.forEach(taskCountByWorkflowStatusGroupVo -> {
            ProjectWorkflowStateGroup workflowStateGroup = taskCountByWorkflowStatusGroupVo.getWorkflowStateGroup();
            Long count = statusCounts.getOrDefault(workflowStateGroup, 0L) + taskCountByWorkflowStatusGroupVo.getTaskCount();
            statusCounts.put(workflowStateGroup, count);
        });
        return statusCounts;
    }

    private TaskAnalyticNumbersDto mapNumbersVo(Long missedDeadlineCount, Long deadlineComingUpCount, Long totalOpenTaskCount, Long totalClosedTaskCount, Long totalTaskCount, Map<ProjectWorkflowStateGroup, Long> statusCounts) {
        TaskAnalyticNumbersDto taskAnalyticNumbersDto = new TaskAnalyticNumbersDto();
        taskAnalyticNumbersDto.setMissedDeadlineCount(missedDeadlineCount);
        taskAnalyticNumbersDto.setDeadlineComingUpCount(deadlineComingUpCount);
        taskAnalyticNumbersDto.setTotalOpenTaskCount(totalOpenTaskCount);
        taskAnalyticNumbersDto.setTotalClosedTaskCount(totalClosedTaskCount);
        taskAnalyticNumbersDto.setTotalTaskCount(totalTaskCount);
        taskAnalyticNumbersDto.setStatusCounts(statusCounts);
        return taskAnalyticNumbersDto;
    }
}
