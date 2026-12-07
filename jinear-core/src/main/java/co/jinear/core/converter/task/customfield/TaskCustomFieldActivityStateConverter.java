package co.jinear.core.converter.task.customfield;

import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldActivityStateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldActivityValueVo;
import co.jinear.core.system.util.TaskCustomFieldValueLabelHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TaskCustomFieldActivityStateConverter {

    private final ObjectMapper objectMapper;

    public TaskCustomFieldActivityStateVo mapStateOfFieldOnTask(TaskCustomFieldDto taskCustomFieldDto, TaskDto taskDto) {
        String taskCustomFieldId = taskCustomFieldDto.getTaskCustomFieldId();
        List<TaskCustomFieldActivityValueVo> activityValues = Optional.ofNullable(taskDto.getCustomFieldsWithValues())
                .orElseGet(List::of)
                .stream()
                .filter(fieldWithValues -> taskCustomFieldId.equals(idOfField(fieldWithValues)))
                .map(TaskCustomFieldWithValuesDto::getValues)
                .flatMap(List::stream)
                .map(this::mapActivityValue)
                .toList();
        return new TaskCustomFieldActivityStateVo(taskCustomFieldDto.getName(), taskCustomFieldDto.getFieldType(), activityValues);
    }

    public String writeAsJson(TaskCustomFieldActivityStateVo taskCustomFieldActivityStateVo) {
        return objectMapper.writeValueAsString(taskCustomFieldActivityStateVo);
    }

    private String idOfField(TaskCustomFieldWithValuesDto taskCustomFieldWithValuesDto) {
        TaskCustomFieldDto taskCustomField = taskCustomFieldWithValuesDto.getTaskCustomField();
        return taskCustomField.getTaskCustomFieldId();
    }

    private TaskCustomFieldActivityValueVo mapActivityValue(TaskCustomFieldValueDto value) {
        String optionIdOrAccountId = TaskCustomFieldValueLabelHelper.optionIdOrAccountIdOf(value);
        String label = TaskCustomFieldValueLabelHelper.labelOf(value);
        return new TaskCustomFieldActivityValueVo(optionIdOrAccountId, label);
    }
}
