package co.jinear.core.converter.task;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TaskListUrlConverterTest extends BaseTest {

    private static final String TASK_URL_TEMPLATE = "https://app.jinear.test/{workspaceName}/task/{taskTag}";
    private static final String HOME_URL = "https://app.jinear.test/home";

    private FeProperties feProperties;
    private TaskListUrlConverter taskListUrlConverter;

    @BeforeEach
    void setUp() {
        feProperties = new FeProperties();
        feProperties.setTaskUrl(TASK_URL_TEMPLATE);
        feProperties.setHomeUrl(HOME_URL);
        taskListUrlConverter = new TaskListUrlConverter(feProperties);
    }

    @Test
    void should_link_to_task_list_of_project_when_tasks_are_in_one_project() {
        List<TaskDto> taskDtos = List.of(buildTask("jit"), buildTask("jit"));

        String url = taskListUrlConverter.urlOfTaskListWithTasksOfWorkspace(taskDtos);

        assertThat(url).isEqualTo("https://app.jinear.test/jinear-it/tasks/jit/tasks");
    }

    @Test
    void should_link_to_all_tasks_when_tasks_are_in_different_projects() {
        List<TaskDto> taskDtos = List.of(buildTask("jit"), buildTask("ops"));

        String url = taskListUrlConverter.urlOfTaskListWithTasksOfWorkspace(taskDtos);

        assertThat(url).isEqualTo("https://app.jinear.test/jinear-it/tasks/all-tasks");
    }

    @Test
    void should_link_to_home_when_task_url_of_the_install_has_another_path() {
        feProperties.setTaskUrl("https://app.jinear.test/t/{taskTag}");
        List<TaskDto> taskDtos = List.of(buildTask("jit"), buildTask("jit"));

        String url = taskListUrlConverter.urlOfTaskListWithTasksOfWorkspace(taskDtos);

        assertThat(url).isEqualTo(HOME_URL);
    }

    private TaskDto buildTask(String projectUsername) {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("jinear-it");
        ProjectDto projectDto = new ProjectDto();
        projectDto.setUsername(projectUsername);
        TaskDto taskDto = new TaskDto();
        taskDto.setWorkspace(workspaceDto);
        taskDto.setProject(projectDto);
        return taskDto;
    }
}
