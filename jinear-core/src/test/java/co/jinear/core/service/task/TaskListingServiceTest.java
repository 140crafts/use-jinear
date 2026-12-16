package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDtoDetailedConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.repository.TaskRepository;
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

    private static final String PROJECT_ID = "project-1";
    private static final String MILESTONE_ID = "milestone-1";
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private TaskSearchRepository taskSearchRepository;
    @Mock
    private TaskDtoDetailedConverter taskDtoDetailedConverter;
    @Mock
    private TaskRepository taskRepository;

    private TaskListingService taskListingService;

    @BeforeEach
    void setUp() {
        taskListingService = new TaskListingService(
                taskSearchRepository,
                taskDtoDetailedConverter,
                taskRepository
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

    @Test
    void should_return_true_when_active_task_exists_in_teams_and_project() {
        when(taskRepository.existsByTeamIdIsInAndProjectIdAndPassiveIdIsNull(TEAM_IDS, PROJECT_ID)).thenReturn(true);

        boolean exists = taskListingService.checkAnyActiveTaskExistsWithGivenTeamsAndProject(TEAM_IDS, PROJECT_ID);

        assertThat(exists).isTrue();
    }

    @Test
    void should_return_false_when_no_active_task_exists_in_teams_and_project() {
        when(taskRepository.existsByTeamIdIsInAndProjectIdAndPassiveIdIsNull(TEAM_IDS, PROJECT_ID)).thenReturn(false);

        boolean exists = taskListingService.checkAnyActiveTaskExistsWithGivenTeamsAndProject(TEAM_IDS, PROJECT_ID);

        assertThat(exists).isFalse();
    }

    @Test
    void should_return_true_when_milestone_has_active_task() {
        when(taskRepository.existsByMilestoneIdAndPassiveIdIsNull(MILESTONE_ID)).thenReturn(true);

        boolean exists = taskListingService.milestoneHasAnyTask(MILESTONE_ID);

        assertThat(exists).isTrue();
    }

    @Test
    void should_return_false_when_milestone_has_no_active_task() {
        when(taskRepository.existsByMilestoneIdAndPassiveIdIsNull(MILESTONE_ID)).thenReturn(false);

        boolean exists = taskListingService.milestoneHasAnyTask(MILESTONE_ID);

        assertThat(exists).isFalse();
    }
}
