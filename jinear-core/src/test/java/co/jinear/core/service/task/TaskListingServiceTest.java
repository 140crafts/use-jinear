package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDtoDetailedConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.repository.TaskSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskListingServiceTest extends BaseTest {

    @Mock
    private TaskSearchRepository taskSearchRepository;
    @Mock
    private TaskDtoDetailedConverter taskDtoDetailedConverter;

    private TaskListingService taskListingService;

    @BeforeEach
    void setUp() {
        taskListingService = new TaskListingService(
                taskSearchRepository,
                taskDtoDetailedConverter
        );
    }

    @Test
    void should_filter_tasks_and_map_each_with_profile_pictures_and_detail() {
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        Page<Task> taskPage = new PageImpl<>(List.of(task), PageRequest.of(1, 1), 5);
        when(taskSearchRepository.filterBy(taskSearchFilterVo)).thenReturn(taskPage);
        when(taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task)).thenReturn(taskDto);

        Page<TaskDto> result = taskListingService.filterTasks(taskSearchFilterVo);

        assertThat(result.getContent()).containsExactly(taskDto);
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getTotalElements()).isEqualTo(5);
    }
}
