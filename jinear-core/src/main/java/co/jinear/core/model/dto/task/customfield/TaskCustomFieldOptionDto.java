package co.jinear.core.model.dto.task.customfield;

import co.jinear.core.model.dto.BaseDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskCustomFieldOptionDto extends BaseDto {

    private String taskCustomFieldOptionId;
    private String taskCustomFieldId;
    private String label;
    @Nullable
    private String color;
    private Integer order;
}
