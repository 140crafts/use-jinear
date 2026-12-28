package co.jinear.core.model.vo.task.customfield;

import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class TaskCustomFieldInitializeVo {

    private String workspaceId;
    private String projectId;
    private String name;
    private String description;
    private TaskCustomFieldType fieldType;
    private Boolean allowMultipleValues;
    private Boolean membersCanAddOptions;
    private Integer maxDecimalPlaces;
    private Boolean required;
    private Boolean showOnCard;
    private AppIconEnumType icon;
    private String iconColor;
    private List<TaskCustomFieldOptionVo> initialOptions;
}
