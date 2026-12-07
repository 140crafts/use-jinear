package co.jinear.core.model.vo.task.customfield;

import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
public class TaskCustomFieldActivityStateVo {

    private final String fieldName;
    private final TaskCustomFieldType fieldType;
    private final List<TaskCustomFieldActivityValueVo> values;
}
