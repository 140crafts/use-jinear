package co.jinear.core.service.task.customfield;

import co.jinear.core.converter.task.customfield.TaskCustomFieldDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.repository.task.TaskCustomFieldOptionRepository;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldOptionOperationService {

    public static final int MAX_OPTION_COUNT_OF_FIELD = 200;

    private static final String MAX_OPTION_COUNT_EXCEEDED_MESSAGE_KEY = "task.custom-field.option.max-count-exceeded";
    private static final String LABEL_TAKEN_MESSAGE_KEY = "task.custom-field.option.label-taken";
    private static final String REORDER_LIST_MISMATCH_MESSAGE_KEY = "task.custom-field.option.reorder-list-mismatch";

    private final TaskCustomFieldOptionRepository taskCustomFieldOptionRepository;
    private final TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    private final TaskCustomFieldDtoConverter taskCustomFieldDtoConverter;
    private final PassiveService passiveService;

    @Transactional
    public TaskCustomFieldOptionDto initializeOption(String taskCustomFieldId, TaskCustomFieldOptionVo taskCustomFieldOptionVo) {
        log.info("Initialize task custom field option has started. taskCustomFieldId: {}, taskCustomFieldOptionVo: {}", taskCustomFieldId, taskCustomFieldOptionVo);
        String label = StringUtils.trim(taskCustomFieldOptionVo.getLabel());
        validateFieldHasFewerThanMaxOptions(taskCustomFieldId);
        validateLabelIsNotTakenIgnoringCase(taskCustomFieldId, label, null);
        int order = taskCustomFieldOptionRetrieveService.retrieveNextAvailableOrderNoOfFieldOptions(taskCustomFieldId);
        TaskCustomFieldOption taskCustomFieldOption = toEntity(taskCustomFieldId, taskCustomFieldOptionVo, order);
        TaskCustomFieldOption saved = taskCustomFieldOptionRepository.saveAndFlush(taskCustomFieldOption);
        return taskCustomFieldDtoConverter.map(saved);
    }

    @Transactional
    public void initializeOptionsOfNewField(String taskCustomFieldId, List<TaskCustomFieldOptionVo> taskCustomFieldOptionVos) {
        log.info("Initialize task custom field options has started. taskCustomFieldId: {}, count: {}", taskCustomFieldId, taskCustomFieldOptionVos.size());
        List<TaskCustomFieldOption> initialOptions = IntStream.range(0, taskCustomFieldOptionVos.size())
                .mapToObj(order -> toEntity(taskCustomFieldId, taskCustomFieldOptionVos.get(order), order))
                .toList();
        taskCustomFieldOptionRepository.saveAllAndFlush(initialOptions);
    }

    @Transactional
    public TaskCustomFieldOptionDto updateLabelAndColor(String taskCustomFieldOptionId, TaskCustomFieldOptionVo taskCustomFieldOptionVo) {
        log.info("Update task custom field option has started. taskCustomFieldOptionId: {}, taskCustomFieldOptionVo: {}", taskCustomFieldOptionId, taskCustomFieldOptionVo);
        TaskCustomFieldOption taskCustomFieldOption = taskCustomFieldOptionRetrieveService.retrieveActiveEntity(taskCustomFieldOptionId);
        String label = StringUtils.trim(taskCustomFieldOptionVo.getLabel());
        validateLabelIsNotTakenIgnoringCase(taskCustomFieldOption.getTaskCustomFieldId(), label, taskCustomFieldOptionId);
        taskCustomFieldOption.setLabel(label);
        taskCustomFieldOption.setColor(StringUtils.trimToNull(taskCustomFieldOptionVo.getColor()));
        TaskCustomFieldOption saved = taskCustomFieldOptionRepository.saveAndFlush(taskCustomFieldOption);
        return taskCustomFieldDtoConverter.map(saved);
    }

    @Transactional
    public void removeOptionKeepingTaskValues(String taskCustomFieldOptionId, String performingAccountId) {
        TaskCustomFieldOption taskCustomFieldOption = taskCustomFieldOptionRetrieveService.retrieveActiveEntity(taskCustomFieldOptionId);
        String passiveId = passiveService.createUserActionPassive(performingAccountId);
        log.info("Remove task custom field option has started. taskCustomFieldOptionId: {}, passiveId: {}", taskCustomFieldOptionId, passiveId);
        taskCustomFieldOption.setPassiveId(passiveId);
        taskCustomFieldOptionRepository.saveAndFlush(taskCustomFieldOption);
        List<TaskCustomFieldOption> remainingActiveOptions = taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(taskCustomFieldOption.getTaskCustomFieldId());
        assignOrderOfListPosition(remainingActiveOptions);
        taskCustomFieldOptionRepository.saveAll(remainingActiveOptions);
    }

    @Transactional
    public void reorderOptionsOfField(String taskCustomFieldId, List<String> orderedTaskCustomFieldOptionIds) {
        log.info("Reorder task custom field options has started. taskCustomFieldId: {}, orderedTaskCustomFieldOptionIds: {}", taskCustomFieldId, orderedTaskCustomFieldOptionIds);
        List<TaskCustomFieldOption> activeOptions = taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(taskCustomFieldId);
        validateOrderedIdsAreExactlyTheActiveOptionsOfField(activeOptions, orderedTaskCustomFieldOptionIds);
        Map<String, TaskCustomFieldOption> activeOptionsById = activeOptions.stream()
                .collect(Collectors.toMap(TaskCustomFieldOption::getTaskCustomFieldOptionId, Function.identity()));
        List<TaskCustomFieldOption> orderedOptions = orderedTaskCustomFieldOptionIds.stream()
                .map(activeOptionsById::get)
                .toList();
        assignOrderOfListPosition(orderedOptions);
        taskCustomFieldOptionRepository.saveAll(orderedOptions);
    }

    private void assignOrderOfListPosition(List<TaskCustomFieldOption> orderedOptions) {
        IntStream.range(0, orderedOptions.size())
                .forEach(order -> orderedOptions.get(order).setOrder(order));
    }

    private TaskCustomFieldOption toEntity(String taskCustomFieldId, TaskCustomFieldOptionVo taskCustomFieldOptionVo, int order) {
        TaskCustomFieldOption taskCustomFieldOption = new TaskCustomFieldOption();
        taskCustomFieldOption.setTaskCustomFieldId(taskCustomFieldId);
        taskCustomFieldOption.setLabel(StringUtils.trim(taskCustomFieldOptionVo.getLabel()));
        taskCustomFieldOption.setColor(StringUtils.trimToNull(taskCustomFieldOptionVo.getColor()));
        taskCustomFieldOption.setOrder(order);
        return taskCustomFieldOption;
    }

    private void validateFieldHasFewerThanMaxOptions(String taskCustomFieldId) {
        long activeOptionCount = taskCustomFieldOptionRetrieveService.countActiveOptionsOfField(taskCustomFieldId);
        if (activeOptionCount >= MAX_OPTION_COUNT_OF_FIELD) {
            throw new BusinessException(MAX_OPTION_COUNT_EXCEEDED_MESSAGE_KEY, MAX_OPTION_COUNT_OF_FIELD);
        }
    }

    private void validateLabelIsNotTakenIgnoringCase(String taskCustomFieldId, String label, String excludedTaskCustomFieldOptionId) {
        if (taskCustomFieldOptionRetrieveService.isLabelTakenIgnoringCaseByAnotherOptionOfField(taskCustomFieldId, label, excludedTaskCustomFieldOptionId)) {
            throw new BusinessException(LABEL_TAKEN_MESSAGE_KEY, label);
        }
    }

    private void validateOrderedIdsAreExactlyTheActiveOptionsOfField(List<TaskCustomFieldOption> activeOptions, List<String> orderedTaskCustomFieldOptionIds) {
        Set<String> existingIds = activeOptions.stream()
                .map(TaskCustomFieldOption::getTaskCustomFieldOptionId)
                .collect(Collectors.toSet());
        Set<String> submittedIds = new HashSet<>(orderedTaskCustomFieldOptionIds);
        if (submittedIds.size() != orderedTaskCustomFieldOptionIds.size() || !existingIds.equals(submittedIds)) {
            throw new BusinessException(REORDER_LIST_MISMATCH_MESSAGE_KEY);
        }
    }
}
