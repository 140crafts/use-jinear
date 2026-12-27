package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDtoDetailedConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskRetrieveServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final Integer PROJECT_TAG_NO = 12;

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskDtoDetailedConverter taskDtoDetailedConverter;

    private TaskRetrieveService taskRetrieveService;

    @BeforeEach
    void setUp() {
        taskRetrieveService = new TaskRetrieveService(
                taskRepository,
                taskDtoDetailedConverter
        );
    }

    @Test
    void should_retrieve_active_task_entity() {
        Task task = new Task();
        when(taskRepository.findByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(Optional.of(task));

        Task result = taskRetrieveService.retrieveEntity(TASK_ID);

        assertThat(result).isSameAs(task);
        verifyNoInteractions(taskDtoDetailedConverter);
    }

    @Test
    void should_throw_exception_when_task_entity_is_missing_or_deleted() {
        when(taskRepository.findByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveService.retrieveEntity(TASK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_each_plain_task_of_workspace() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRepository.findAllByWorkspaceIdAndTaskIdIsInAndPassiveIdIsNullOrderByTaskIdAsc(WORKSPACE_ID, Set.of(TASK_ID))).thenReturn(List.of(task));
        when(taskDtoDetailedConverter.map(task)).thenReturn(taskDto);

        List<TaskDto> result = taskRetrieveService.retrieveEachPlainOrderedByTaskId(WORKSPACE_ID, Set.of(TASK_ID));

        assertThat(result).containsExactly(taskDto);
    }

    @Test
    void should_throw_exception_when_one_of_the_tasks_is_missing() {
        Task task = new Task();
        when(taskRepository.findAllByWorkspaceIdAndTaskIdIsInAndPassiveIdIsNullOrderByTaskIdAsc(WORKSPACE_ID, Set.of(TASK_ID, "task-2"))).thenReturn(List.of(task));
        when(taskDtoDetailedConverter.map(task)).thenReturn(new TaskDto());

        assertThatThrownBy(() -> taskRetrieveService.retrieveEachPlainOrderedByTaskId(WORKSPACE_ID, Set.of(TASK_ID, "task-2")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_plain_task_without_profile_pictures_and_detail() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRepository.findByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(Optional.of(task));
        when(taskDtoDetailedConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskRetrieveService.retrievePlain(TASK_ID);

        assertThat(result).isSameAs(taskDto);
    }

    @Test
    void should_throw_exception_when_plain_task_is_missing_or_deleted() {
        when(taskRepository.findByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveService.retrievePlain(TASK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_task_with_profile_pictures_and_detail() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRepository.findByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(Optional.of(task));
        when(taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task)).thenReturn(taskDto);

        TaskDto result = taskRetrieveService.retrieve(TASK_ID);

        assertThat(result).isSameAs(taskDto);
    }

    @Test
    void should_throw_exception_when_detailed_task_is_missing_or_deleted() {
        when(taskRepository.findByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveService.retrieve(TASK_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_task_by_workspace_project_and_project_tag_number() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskRepository.findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID, PROJECT_TAG_NO)).thenReturn(Optional.of(task));
        when(taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task)).thenReturn(taskDto);

        TaskDto result = taskRetrieveService.retrieve(WORKSPACE_ID, PROJECT_ID, PROJECT_TAG_NO);

        assertThat(result).isSameAs(taskDto);
    }

    @Test
    void should_throw_exception_when_project_tag_number_is_unknown() {
        when(taskRepository.findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID, PROJECT_TAG_NO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskRetrieveService.retrieve(WORKSPACE_ID, PROJECT_ID, PROJECT_TAG_NO))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_bucket_number_of_tasks_created_after_date() {
        Date createdAfter = new Date();
        when(taskRepository.countAllByCreatedDateAfterAndPassiveIdIsNull(createdAfter)).thenReturn(7L);

        SizeBucket sizeBucket = taskRetrieveService.approximateTasksCreatedAfter(createdAfter);

        assertThat(sizeBucket).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
    }
}
