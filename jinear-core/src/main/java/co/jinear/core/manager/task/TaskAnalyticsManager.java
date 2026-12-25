package co.jinear.core.manager.task;

import co.jinear.core.model.dto.task.TaskAnalyticNumbersDto;
import co.jinear.core.model.response.task.TaskNumbersResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskAnalyticsService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskAnalyticsManager {

    private final TaskAnalyticsService taskAnalyticsService;
    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;

    public TaskNumbersResponse retrieveTaskNumbers(String workspaceId, String projectId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        log.info("Retrieve task numbers has started. workspaceId: {}, projectId: {}", workspaceId, projectId);
        validateAccess(workspaceId, projectId, currentAccountId);
        TaskAnalyticNumbersDto taskAnalyticNumbersDto = taskAnalyticsService.retrieveNumbers(workspaceId,projectId, ZonedDateTime.now());
        return mapResponse(taskAnalyticNumbersDto);
    }

    private void validateAccess(String workspaceId, String projectId, String currentAccountId) {
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
    }

    private TaskNumbersResponse mapResponse(TaskAnalyticNumbersDto taskAnalyticNumbersDto) {
        TaskNumbersResponse taskNumbersResponse = new TaskNumbersResponse();
        taskNumbersResponse.setTaskAnalyticNumbersDto(taskAnalyticNumbersDto);
        return taskNumbersResponse;
    }
}
