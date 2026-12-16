package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.richtext.RichTextDto;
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

    private TaskDtoDetailedConverter taskDtoDetailedConverter;

    @BeforeEach
    void setUp() {
        taskDtoDetailedConverter = new TaskDtoDetailedConverter(
                taskDtoConverter,
                richTextRetrieveService
        );
    }

    @Test
    void should_map_without_description() {
        Task task = new Task();
        TaskDto taskDto = new TaskDto();
        when(taskDtoConverter.map(task)).thenReturn(taskDto);

        TaskDto result = taskDtoDetailedConverter.map(task);

        assertThat(result).isSameAs(taskDto);
        verifyNoInteractions(richTextRetrieveService);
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
