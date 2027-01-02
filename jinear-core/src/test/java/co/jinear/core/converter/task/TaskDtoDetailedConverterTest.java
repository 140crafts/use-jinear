package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskDtoDetailedConverterTest extends BaseTest {

    private static final String TASK_ID = "task-1";

    @Mock
    private TaskDtoConverter taskDtoConverter;
    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private RelatedTaskDtoConverter relatedTaskDtoConverter;

    private TaskDtoDetailedConverter taskDtoDetailedConverter;

    @BeforeEach
    void setUp() {
        taskDtoDetailedConverter = new TaskDtoDetailedConverter(
                taskDtoConverter,
                richTextRetrieveService,
                relatedTaskDtoConverter
        );
    }

    @Test
    void should_map_without_description() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskDtoDetailedConverter.map(task);

        assertThat(result).isSameAs(taskDto);
        verifyNoInteractions(richTextRetrieveService, relatedTaskDtoConverter);
    }

    @Test
    void should_map_and_fill_task_that_it_was_duplicated_from() {
        Task duplicatedFromTask = new Task();
        Task task = new Task();
        task.setDuplicatedFromTask(duplicatedFromTask);
        TaskDto taskDto = new TaskDto();
        RelatedTaskDto duplicatedFromTaskDto = new RelatedTaskDto();
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(relatedTaskDtoConverter.map(duplicatedFromTask)).thenReturn(duplicatedFromTaskDto);

        TaskDto result = taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task);

        assertThat(result.getDuplicatedFromTask()).isSameAs(duplicatedFromTaskDto);
    }

    @Test
    void should_leave_out_task_that_it_was_duplicated_from_when_that_task_is_deleted() {
        Task duplicatedFromTask = new Task();
        duplicatedFromTask.setPassiveId("passive-1");
        Task task = new Task();
        task.setDuplicatedFromTask(duplicatedFromTask);
        TaskDto taskDto = new TaskDto();
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task);

        assertThat(result.getDuplicatedFromTask()).isNull();
        verifyNoInteractions(relatedTaskDtoConverter);
    }

    @Test
    void should_map_and_fill_description() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        RichTextDto description = new RichTextDto();
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(richTextRetrieveService.retrieveByRelatedObject(TASK_ID, RichTextType.TASK_DETAIL)).thenReturn(Optional.of(description));

        TaskDto result = taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task);

        assertThat(result).isSameAs(taskDto);
        assertThat(result.getDescription()).isSameAs(description);
    }

    @Test
    void should_map_without_description_when_task_has_none() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(richTextRetrieveService.retrieveByRelatedObject(TASK_ID, RichTextType.TASK_DETAIL)).thenReturn(Optional.empty());

        TaskDto result = taskDtoDetailedConverter.mapAndRetrieveProfilePicturesAndTaskDetail(task);

        assertThat(result.getDescription()).isNull();
    }
}
