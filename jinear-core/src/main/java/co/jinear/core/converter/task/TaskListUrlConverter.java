package co.jinear.core.converter.task;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TaskListUrlConverter {

    private static final String TASK_PATH = "/{workspaceName}/task/{taskTag}";
    private static final String TASKS_OF_PROJECT_PATH = "/{workspaceName}/tasks/{projectUsername}/tasks";
    private static final String TASKS_OF_ALL_PROJECTS_PATH = "/{workspaceName}/tasks/all-tasks";

    private final FeProperties feProperties;

    public String urlOfTaskListWithTasksOfWorkspace(List<TaskDto> taskDtosOfWorkspace) {
        String taskUrl = feProperties.getTaskUrl();
        Optional<String> workspaceUsername = taskDtosOfWorkspace.stream()
                .findFirst()
                .map(TaskDto::getWorkspace)
                .map(WorkspaceDto::getUsername);
        if (!taskUrl.endsWith(TASK_PATH) || workspaceUsername.isEmpty()) {
            return feProperties.getHomeUrl();
        }
        String taskListPath = pathOfTaskListWithTasks(taskDtosOfWorkspace)
                .replace("{workspaceName}", workspaceUsername.get());
        return StringUtils.removeEnd(taskUrl, TASK_PATH) + taskListPath;
    }

    private String pathOfTaskListWithTasks(List<TaskDto> taskDtosOfWorkspace) {
        List<String> projectUsernames = taskDtosOfWorkspace.stream()
                .map(TaskDto::getProject)
                .map(ProjectDto::getUsername)
                .distinct()
                .toList();
        if (projectUsernames.size() == 1) {
            return TASKS_OF_PROJECT_PATH.replace("{projectUsername}", projectUsernames.getFirst());
        }
        return TASKS_OF_ALL_PROJECTS_PATH;
    }
}
