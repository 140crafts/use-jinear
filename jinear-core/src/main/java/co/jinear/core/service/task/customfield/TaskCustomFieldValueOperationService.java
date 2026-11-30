package co.jinear.core.service.task.customfield;

import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.repository.task.TaskCustomFieldValueRepository;
import co.jinear.core.service.passive.PassiveService;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskCustomFieldValueOperationService {

    private final TaskCustomFieldValueRepository taskCustomFieldValueRepository;
    private final PassiveService passiveService;
    private final EntityManager entityManager;

    @Transactional
    public void replaceValuesOfTaskField(String taskId, TaskCustomFieldValueVo taskCustomFieldValueVo, String performingAccountId) {
        log.info("Replace task custom field value has started. taskId: {}, taskCustomFieldValueVo: {}", taskId, taskCustomFieldValueVo);
        clearValuesOfTaskField(taskId, taskCustomFieldValueVo.getTaskCustomFieldId(), performingAccountId);
        List<TaskCustomFieldValue> valueRows = toValueRows(taskId, taskCustomFieldValueVo);
        saveAndClearTheSession(valueRows);
    }

    @Transactional
    public void clearValuesOfTaskField(String taskId, String taskCustomFieldId, String performingAccountId) {
        String passiveId = passiveService.createUserActionPassive(performingAccountId);
        log.info("Clear task custom field value has started. taskId: {}, taskCustomFieldId: {}, passiveId: {}", taskId, taskCustomFieldId, passiveId);
        taskCustomFieldValueRepository.passivizeActiveValuesOfTaskField(taskId, taskCustomFieldId, passiveId);
    }

    @Transactional
    public void initializeValuesOfNewTask(String taskId, List<TaskCustomFieldValueVo> taskCustomFieldValueVos) {
        log.info("Initialize task custom field values has started. taskId: {}, taskCustomFieldValueVos: {}", taskId, taskCustomFieldValueVos);
        List<TaskCustomFieldValue> valueRows = taskCustomFieldValueVos.stream()
                .map(taskCustomFieldValueVo -> toValueRows(taskId, taskCustomFieldValueVo))
                .flatMap(List::stream)
                .toList();
        saveAndClearTheSession(valueRows);
    }

    @Transactional
    public void passivizeValuesOfFieldOnAllTasks(String taskCustomFieldId, String passiveId) {
        log.info("Passivize all values of task custom field has started. taskCustomFieldId: {}, passiveId: {}", taskCustomFieldId, passiveId);
        taskCustomFieldValueRepository.passivizeActiveValuesOfFieldOnAllTasks(taskCustomFieldId, passiveId);
    }

    // A saved row has only ids, so a read in the same request would get it without its field, option and account.
    private void saveAndClearTheSession(List<TaskCustomFieldValue> valueRows) {
        taskCustomFieldValueRepository.saveAllAndFlush(valueRows);
        entityManager.clear();
    }

    private List<TaskCustomFieldValue> toValueRows(String taskId, TaskCustomFieldValueVo taskCustomFieldValueVo) {
        String taskCustomFieldId = taskCustomFieldValueVo.getTaskCustomFieldId();
        String textValue = StringUtils.trimToNull(taskCustomFieldValueVo.getTextValue());
        List<String> optionIds = Optional.ofNullable(taskCustomFieldValueVo.getOptionIds()).orElseGet(List::of);
        List<String> accountIds = Optional.ofNullable(taskCustomFieldValueVo.getAccountIds()).orElseGet(List::of);
        List<TaskCustomFieldValue> valueRows = new ArrayList<>();
        addValueRowIfPresent(valueRows, taskId, taskCustomFieldId, textValue, TaskCustomFieldValue::setTextValue);
        addValueRowIfPresent(valueRows, taskId, taskCustomFieldId, taskCustomFieldValueVo.getNumberValue(), TaskCustomFieldValue::setNumberValue);
        addValueRowIfPresent(valueRows, taskId, taskCustomFieldId, taskCustomFieldValueVo.getDateValue(), TaskCustomFieldValue::setDateValue);
        addValueRowIfPresent(valueRows, taskId, taskCustomFieldId, taskCustomFieldValueVo.getBooleanValue(), TaskCustomFieldValue::setBooleanValue);
        optionIds.forEach(optionId -> addValueRowIfPresent(valueRows, taskId, taskCustomFieldId, optionId, TaskCustomFieldValue::setOptionId));
        accountIds.forEach(accountId -> addValueRowIfPresent(valueRows, taskId, taskCustomFieldId, accountId, TaskCustomFieldValue::setAccountId));
        return valueRows;
    }

    private <T> void addValueRowIfPresent(List<TaskCustomFieldValue> valueRows, String taskId, String taskCustomFieldId, T valueOfTheRow, BiConsumer<TaskCustomFieldValue, T> setterOfTheValueColumn) {
        if (Objects.isNull(valueOfTheRow)) {
            return;
        }
        TaskCustomFieldValue valueRow = new TaskCustomFieldValue();
        valueRow.setTaskId(taskId);
        valueRow.setTaskCustomFieldId(taskCustomFieldId);
        setterOfTheValueColumn.accept(valueRow, valueOfTheRow);
        valueRows.add(valueRow);
    }
}
