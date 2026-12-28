package co.jinear.core.validator.task;

import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskBoardAccessValidator {

    private final TaskBoardRetrieveService taskBoardRetrieveService;
    private final ProjectAccessValidator projectAccessValidator;

    public void validateHasTaskBoardAccess(String taskBoardId, String currentAccountId) {
        TaskBoardDto taskBoardDto = taskBoardRetrieveService.retrieve(taskBoardId);
        validateHasTaskBoardAccess(taskBoardDto, currentAccountId);
    }

    public void validateHasTaskBoardAccess(TaskBoardDto taskBoardDto, String currentAccountId) {
        projectAccessValidator.validateProjectAccess(currentAccountId, taskBoardDto.getProjectId());
    }

    public void validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(String taskBoardId, String currentAccountId) {
        TaskBoardDto taskBoardDto = taskBoardRetrieveService.retrieve(taskBoardId);
        validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(taskBoardDto, currentAccountId);
    }

    public void validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(TaskBoardDto taskBoardDto, String currentAccountId) {
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(currentAccountId, taskBoardDto.getWorkspaceId(), taskBoardDto.getProjectId());
    }
}
