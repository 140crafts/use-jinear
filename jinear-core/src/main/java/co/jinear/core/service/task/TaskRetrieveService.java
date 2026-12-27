package co.jinear.core.service.task;

import co.jinear.core.converter.task.TaskDtoDetailedConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
@Service
public class TaskRetrieveService {

    private final TaskRepository taskRepository;
    private final TaskDtoDetailedConverter taskDtoDetailedConverter;

    public Task retrieveEntity(String taskId) {
        return taskRepository.findByTaskIdAndPassiveIdIsNull(taskId)
                .orElseThrow(NotFoundException::new);
    }

    public TaskDto retrievePlain(String taskId) {
        return taskRepository.findByTaskIdAndPassiveIdIsNull(taskId)
                .map(taskDtoDetailedConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public List<TaskDto> retrieveEachPlainOrderedByTaskId(String workspaceId, Set<String> taskIds) {
        List<TaskDto> taskDtos = taskRepository.findAllByWorkspaceIdAndTaskIdIsInAndPassiveIdIsNullOrderByTaskIdAsc(workspaceId, taskIds)
                .stream()
                .map(taskDtoDetailedConverter::map)
                .toList();
        if (taskDtos.size() != taskIds.size()) {
            throw new NotFoundException();
        }
        return taskDtos;
    }

    public TaskDto retrieve(String taskId) {
        return taskRepository.findByTaskIdAndPassiveIdIsNull(taskId)
                .map(taskDtoDetailedConverter::mapAndRetrieveProfilePicturesAndTaskDetail)
                .orElseThrow(NotFoundException::new);
    }

    public TaskDto retrieve(String workspaceId, String projectId, Integer projectTagNo) {
        return taskRepository.findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(workspaceId, projectId, projectTagNo)
                .map(taskDtoDetailedConverter::mapAndRetrieveProfilePicturesAndTaskDetail)
                .orElseThrow(NotFoundException::new);
    }

    public SizeBucket approximateTasksCreatedAfter(Date createdAfter) {
        return SizeBucket.from(taskRepository.countAllByCreatedDateAfterAndPassiveIdIsNull(createdAfter));
    }
}
