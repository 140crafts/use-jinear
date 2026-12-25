package co.jinear.core.model.dto.task.customfield;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskCustomFieldDto extends BaseDto {

    private String taskCustomFieldId;
    private String workspaceId;
    @Nullable
    private String projectId;
    private String name;
    @Nullable
    private String description;
    private TaskCustomFieldType fieldType;
    private Integer order;
    private Boolean allowMultipleValues;
    private Boolean membersCanAddOptions;
    @Nullable
    private Integer maxDecimalPlaces;
    private Boolean required;
    private Boolean showOnCard;
    @Nullable
    private AppIconEnumType icon;
    @Nullable
    private String iconColor;
    @Nullable
    private List<TaskCustomFieldOptionDto> activeOptions;
}
