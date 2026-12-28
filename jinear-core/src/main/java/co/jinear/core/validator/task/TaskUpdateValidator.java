package co.jinear.core.validator.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.task.TaskDateUpdateRequest;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.system.util.ZonedDateHelper;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TaskUpdateValidator {

    private final ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    private final TopicRetrieveService topicRetrieveService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;

    public void validateWorkflowStatusIsInEachTaskProject(String workflowStatusId, Collection<String> projectIdsOfTasks) {
        ProjectWorkflowStatusDto workflowStatus = projectWorkflowStatusRetrieveService.retrieve(workflowStatusId);
        boolean isInEachTaskProject = projectIdsOfTasks.stream().allMatch(projectId -> projectId.equals(workflowStatus.getProjectId()));
        if (!isInEachTaskProject) {
            throw new BusinessException("task.workflow-status.not-in-task-project");
        }
    }

    public void validateTopicIsInEachTaskProject(String topicId, Collection<String> projectIdsOfTasks) {
        String projectIdOfTopic = topicRetrieveService.retrieveOptional(topicId)
                .map(TopicDto::getProjectId)
                .orElseThrow(NoAccessException::new);
        boolean isInEachTaskProject = projectIdsOfTasks.stream().allMatch(projectIdOfTopic::equalsIgnoreCase);
        if (!isInEachTaskProject) {
            throw new NoAccessException();
        }
    }

    public void validateAssigneeIsWorkspaceMemberAndMemberOfEachTaskProject(String assigneeId, String workspaceId, Collection<String> projectIdsOfTasks) {
        workspaceValidator.validateHasAccess(assigneeId, workspaceId);
        projectIdsOfTasks.forEach(projectId -> projectAccessValidator.validateProjectMember(assigneeId, projectId));
    }

    public void validateDueDateIsAfterAssignedDate(TaskDateUpdateRequest taskDateUpdateRequest, String timeZone) {
        ZonedDateTime assignedDate = Optional.of(taskDateUpdateRequest)
                .map(TaskDateUpdateRequest::getAssignedDate)
                .map(date -> ZonedDateHelper.atTimeZone(date, timeZone))
                .orElse(null);
        ZonedDateTime dueDate = Optional.of(taskDateUpdateRequest)
                .map(TaskDateUpdateRequest::getDueDate)
                .map(date -> ZonedDateHelper.atTimeZone(date, timeZone))
                .orElse(null);
        if (Objects.isNull(assignedDate) || Objects.isNull(dueDate)) {
            return;
        }

        boolean isSameDay = checkIfDueDateAndAssignedDateIsSameDay(assignedDate, dueDate);
        boolean isDueDatePrecise = Boolean.TRUE.equals(taskDateUpdateRequest.getHasPreciseDueDate());
        boolean isDueDateNotPreciseAndBothDatesAreSameDay = isSameDay && !isDueDatePrecise;
        boolean isAssignedDateAfter = assignedDate.isAfter(dueDate);
        if (isAssignedDateAfter && !isDueDateNotPreciseAndBothDatesAreSameDay) {
            throw new BusinessException("task.reminder.due-date-not-future");
        }
    }

    private boolean checkIfDueDateAndAssignedDateIsSameDay(ZonedDateTime assignedDate, ZonedDateTime dueDate) {
        return dueDate.truncatedTo(ChronoUnit.DAYS).equals(assignedDate.truncatedTo(ChronoUnit.DAYS));
    }
}
