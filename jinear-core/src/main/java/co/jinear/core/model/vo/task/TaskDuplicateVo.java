package co.jinear.core.model.vo.task;

import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;
import java.util.Set;

@Getter
@Setter
@ToString
public class TaskDuplicateVo {

    private TaskDto sourceTask;
    private String performedBy;
    private String performedBySessionId;
    private String activeTopicId;
    private String visibleParentTaskId;
    private Set<String> accountIdsWithProjectAccess;
    private List<TaskCustomFieldDto> activeCustomFields;
}
