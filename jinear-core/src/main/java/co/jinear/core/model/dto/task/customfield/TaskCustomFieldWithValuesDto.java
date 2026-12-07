package co.jinear.core.model.dto.task.customfield;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class TaskCustomFieldWithValuesDto {

    private TaskCustomFieldDto taskCustomField;
    private List<TaskCustomFieldValueDto> values;
}
