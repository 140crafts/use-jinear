package co.jinear.core.service.task.customfield;

import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.repository.task.TaskCustomFieldOptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldOptionRetrieveService {

    private final TaskCustomFieldOptionRepository taskCustomFieldOptionRepository;
    private final TaskCustomFieldDtoConverter taskCustomFieldDtoConverter;

    public TaskCustomFieldOption retrieveActiveEntity(String taskCustomFieldOptionId) {
        log.info("Retrieve active task custom field option entity has started. taskCustomFieldOptionId: {}", taskCustomFieldOptionId);
        return taskCustomFieldOptionRepository.findByTaskCustomFieldOptionIdAndPassiveIdIsNull(taskCustomFieldOptionId)
                .orElseThrow(NotFoundException::new);
    }

    public TaskCustomFieldOptionDto retrieveActiveOption(String taskCustomFieldOptionId) {
        TaskCustomFieldOption taskCustomFieldOption = retrieveActiveEntity(taskCustomFieldOptionId);
        return taskCustomFieldDtoConverter.map(taskCustomFieldOption);
    }

    public List<TaskCustomFieldOption> retrieveActiveEntitiesOfFieldInOrder(String taskCustomFieldId) {
        log.info("Retrieve active task custom field option entities of field has started. taskCustomFieldId: {}", taskCustomFieldId);
        return taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(taskCustomFieldId);
    }

    public Map<String, List<TaskCustomFieldOptionDto>> retrieveActiveOptionsGroupedByFieldId(Collection<String> taskCustomFieldIds) {
        log.info("Retrieve active task custom field options grouped by field id has started. taskCustomFieldIds: {}", taskCustomFieldIds);
        if (taskCustomFieldIds.isEmpty()) {
            return Map.of();
        }
        return taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdInAndPassiveIdIsNullOrderByOrderAsc(taskCustomFieldIds).stream()
                .map(taskCustomFieldDtoConverter::map)
                .collect(Collectors.groupingBy(TaskCustomFieldOptionDto::getTaskCustomFieldId));
    }

    public long countActiveOptionsOfField(String taskCustomFieldId) {
        return taskCustomFieldOptionRepository.countAllByTaskCustomFieldIdAndPassiveIdIsNull(taskCustomFieldId);
    }

    public int retrieveNextAvailableOrderNoOfFieldOptions(String taskCustomFieldId) {
        return taskCustomFieldOptionRepository.findFirstByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderDesc(taskCustomFieldId)
                .map(TaskCustomFieldOption::getOrder)
                .map(order -> order + 1)
                .orElse(0);
    }

    public boolean isLabelTakenIgnoringCaseByAnotherOptionOfField(String taskCustomFieldId, String label, String excludedTaskCustomFieldOptionId) {
        return taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase(taskCustomFieldId, label).stream()
                .anyMatch(optionId -> !Objects.equals(optionId, excludedTaskCustomFieldOptionId));
    }
}
