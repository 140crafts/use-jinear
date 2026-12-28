package co.jinear.core.converter.task;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskUrlConverterTest extends BaseTest {

    private static final String TASK_URL_TEMPLATE = "https://app.jinear.test/{workspaceName}/task/{taskTag}";
    private static final String TASK_ID = "task-1";

    private TaskUrlConverter taskUrlConverter;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setTaskUrl(TASK_URL_TEMPLATE);
        taskUrlConverter = new TaskUrlConverter(feProperties);
    }

    @Test
    void should_fill_task_url_with_workspace_username_and_task_tag() {
        TaskDto taskDto = buildTask(buildWorkspace(), buildProject(), 12);

        taskUrlConverter.fillUrl(taskDto);

        assertThat(taskDto.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/task/jit-12");
    }

    @Test
    void should_use_task_id_in_url_when_project_is_missing() {
        TaskDto taskDto = buildTask(buildWorkspace(), null, 12);

        taskUrlConverter.fillUrl(taskDto);

        assertThat(taskDto.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/task/task-1");
    }

    @Test
    void should_use_task_id_in_url_when_project_tag_number_is_missing() {
        TaskDto taskDto = buildTask(buildWorkspace(), buildProject(), null);

        String url = taskUrlConverter.taskUrl(taskDto);

        assertThat(url).isEqualTo("https://app.jinear.test/jinear-it/task/task-1");
    }

    @Test
    void should_leave_workspace_part_empty_when_workspace_is_missing() {
        TaskDto taskDto = buildTask(null, buildProject(), 12);

        String url = taskUrlConverter.taskUrl(taskDto);

        assertThat(url).isEqualTo("https://app.jinear.test//task/jit-12");
    }

    @Test
    void should_fill_related_task_url_with_workspace_username_and_task_tag() {
        RelatedTaskDto relatedTaskDto = new RelatedTaskDto();
        relatedTaskDto.setTaskId(TASK_ID);
        relatedTaskDto.setWorkspace(buildWorkspace());
        relatedTaskDto.setProject(buildProject());
        relatedTaskDto.setProjectTagNo(7);

        taskUrlConverter.fillUrl(relatedTaskDto);

        assertThat(relatedTaskDto.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/task/jit-7");
    }

    private TaskDto buildTask(WorkspaceDto workspaceDto, ProjectDto projectDto, Integer projectTagNo) {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspace(workspaceDto);
        taskDto.setProject(projectDto);
        taskDto.setProjectTagNo(projectTagNo);
        return taskDto;
    }

    private WorkspaceDto buildWorkspace() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("jinear-it");
        return workspaceDto;
    }

    private ProjectDto buildProject() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setTag("jit");
        return projectDto;
    }
}
