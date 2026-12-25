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

    public Long countAllByProjectId(String projectId) {
        log.info("Count all by project id has started for projectId: {}", projectId);
        Long count = taskAnalyticsRepository.countAllByProjectId(projectId);
        log.info("Found [{}] tasks with projectId: {}", count, projectId);
        return count;
    }

    public Long retrieveMaxProjectTagNo(String projectId) {
        log.info("Retrieve max project tag no has started for projectId: {}", projectId);
        Long max = taskAnalyticsRepository.getMaxProjectTagNo(projectId).orElse(0L);
        log.info("Retrieve max project tag no has completed: max: {}, projectId: {}", max, projectId);
        return max;
    }

    public TaskAnalyticNumbersDto retrieveNumbers(String workspaceId, String projectId, ZonedDateTime relativeDate) {
        log.info("Retrieve numbers has started. workspaceId: {}, projectId: {}, relativeDate: {}", workspaceId, projectId, relativeDate);
        Long missedDeadlineCount = countTasksBeforeDateWithStatus(workspaceId, projectId, UNDONE_STATES, relativeDate);
        Long deadlineComingUpCount = countTasksWithinDateWithStatus(workspaceId, projectId, UNDONE_STATES, relativeDate, relativeDate.plusDays(SIGHT));
        Long totalOpenTaskCount = countTasksWithStatus(workspaceId, projectId, UNDONE_STATES);
        Long totalClosedTaskCount = countTasksWithStatus(workspaceId, projectId, CLOSED_STATES);
        Long totalTaskCount = countTasksWithStatus(workspaceId, projectId, Arrays.stream(ProjectWorkflowStateGroup.values()).toList());
        Map<ProjectWorkflowStateGroup, Long> statusCounts = countTasksByWorkflowStatusGroups(workspaceId, projectId);
        return mapNumbersVo(missedDeadlineCount, deadlineComingUpCount, totalOpenTaskCount, totalClosedTaskCount, totalTaskCount, statusCounts);
    }

    private Long countTasksBeforeDateWithStatus(String workspaceId, String projectId, List<ProjectWorkflowStateGroup> projectWorkflowStateGroup, ZonedDateTime beforeDate) {
        log.info("Count tasks before date with status has started. workspaceId: {}, projectId: {}, projectWorkflowStateGroupList: {}, beforeDate: {}", workspaceId, projectId, StringUtils.join(projectWorkflowStateGroup, COMMA_SEPARATOR), beforeDate);
        return taskAnalyticsRepository.countTasksBeforeDateWithStatus(workspaceId, projectId, projectWorkflowStateGroup, beforeDate);
    }

    private Long countTasksWithinDateWithStatus(String workspaceId, String projectId, List<ProjectWorkflowStateGroup> projectWorkflowStateGroup, ZonedDateTime relativeDateStart, ZonedDateTime relativeDateEnd) {
        log.info("Count tasks within date with status has started. workspaceId: {}, projectId: {}, projectWorkflowStateGroupList: {}, relativeDateStart: {}, relativeDateEnd: {}", workspaceId, projectId, StringUtils.join(projectWorkflowStateGroup, COMMA_SEPARATOR), relativeDateStart, relativeDateEnd);
        return taskAnalyticsRepository.countTasksWithinDateWithStatus(workspaceId, projectId, projectWorkflowStateGroup, relativeDateStart, relativeDateEnd);
    }

    private Long countTasksWithStatus(String workspaceId, String projectId, List<ProjectWorkflowStateGroup> workflowStateGroups) {
        log.info("Count tasks with status has started. workspaceId: {}, projectId: {}, projectWorkflowStateGroupList: {}", workspaceId, projectId, StringUtils.join(workflowStateGroups, COMMA_SEPARATOR));
        return taskAnalyticsRepository.countAllByWorkspaceIdAndProjectIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNull(workspaceId, projectId, workflowStateGroups);
    }

    private Map<ProjectWorkflowStateGroup, Long> countTasksByWorkflowStatusGroups(String workspaceId, String projectId) {
        log.info("Count tasks by workflow status groups has started. workspaceId: {}, projectId: {}", workspaceId, projectId);
        List<TaskCountByWorkflowStatusGroupVo> taskCountByWorkflowStatusGroupVos = taskAnalyticsRepository.countTasksByWorkflowStatusGroups(workspaceId, projectId);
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
