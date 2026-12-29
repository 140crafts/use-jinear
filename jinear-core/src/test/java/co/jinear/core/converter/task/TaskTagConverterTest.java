package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.TaskDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TaskTagConverterTest extends BaseTest {

    private TaskTagConverter taskTagConverter;

    @BeforeEach
    void setUp() {
        taskTagConverter = new TaskTagConverter();
    }

    @Test
    void should_join_project_tag_and_project_tag_number_with_hyphen() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setTag("jit");
        TaskDto taskDto = new TaskDto();
        taskDto.setProject(projectDto);
        taskDto.setProjectTagNo(12);

        String taskTag = taskTagConverter.retrieveTaskTag(taskDto);

        assertThat(taskTag).isEqualTo("jit-12");
    }

    @Test
    void should_return_only_number_when_project_is_missing() {
        TaskDto taskDto = new TaskDto();
        taskDto.setProjectTagNo(12);

        String taskTag = taskTagConverter.retrieveTaskTag(taskDto);

        assertThat(taskTag).isEqualTo("12");
    }

    @Test
    void should_return_empty_tag_when_project_and_number_are_missing() {
        TaskDto taskDto = new TaskDto();

        String taskTag = taskTagConverter.retrieveTaskTag(taskDto);

        assertThat(taskTag).isEmpty();
    }
}
