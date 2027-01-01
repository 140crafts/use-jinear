package co.jinear.core.converter.task;

import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskDtoDetailedConverter {

    private final TaskDtoConverter taskDtoConverter;
    private final RichTextRetrieveService richTextRetrieveService;
    private final RelatedTaskDtoConverter relatedTaskDtoConverter;

    public TaskDto map(Task task) {
        return taskDtoConverter.map(task);
    }

    public TaskDto mapAndRetrieveProfilePicturesAndTaskDetail(Task task) {
        TaskDto taskDto = map(task);
        return Optional.ofNullable(taskDto)
                .map(this::fillRichTextDto)
                .map(mappedTaskDto -> fillDuplicatedFromTaskIfNotDeleted(task, mappedTaskDto))
                .orElse(null);
    }

    private TaskDto fillRichTextDto(TaskDto taskDto) {
        log.info("Retrieve rich text dto has started.");
        richTextRetrieveService.retrieveByRelatedObject(taskDto.getTaskId(), RichTextType.TASK_DETAIL)
                .ifPresent(taskDto::setDescription);
        return taskDto;
    }

    private TaskDto fillDuplicatedFromTaskIfNotDeleted(Task task, TaskDto taskDto) {
        Optional.ofNullable(task.getDuplicatedFromTask())
                .filter(duplicatedFromTask -> Objects.isNull(duplicatedFromTask.getPassiveId()))
                .map(relatedTaskDtoConverter::map)
                .ifPresent(taskDto::setDuplicatedFromTask);
        return taskDto;
    }
}
