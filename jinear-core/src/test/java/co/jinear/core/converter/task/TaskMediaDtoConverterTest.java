package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.media.MediaDtoConverter;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskMediaDto;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.vo.task.TaskMediaVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskMediaDtoConverterTest extends BaseTest {

    @Mock
    private TaskDtoConverter taskDtoConverter;
    @Mock
    private MediaDtoConverter mediaDtoConverter;

    private TaskMediaDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new TaskMediaDtoConverterImpl(taskDtoConverter, mediaDtoConverter);
    }

    @Test
    void should_map_task_and_media_through_their_converters() {
        Task task = new Task();
        Media media = new Media();
        TaskDto taskDto = new TaskDto();
        MediaDto mediaDto = new MediaDto();
        TaskMediaVo vo = new TaskMediaVo();
        vo.setTask(task);
        vo.setMedia(media);
        when(taskDtoConverter.map(task)).thenReturn(taskDto);
        when(mediaDtoConverter.map(media)).thenReturn(mediaDto);

        TaskMediaDto result = converter.convert(vo);

        assertThat(result.getTask()).isSameAs(taskDto);
        assertThat(result.getMedia()).isSameAs(mediaDto);
    }

    @Test
    void should_map_null_to_null() {
        TaskMediaDto convertedNullTaskMedia = converter.convert(null);

        assertThat(convertedNullTaskMedia).isNull();
    }
}
