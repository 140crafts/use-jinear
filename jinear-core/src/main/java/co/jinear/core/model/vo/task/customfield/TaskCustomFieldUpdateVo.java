package co.jinear.core.model.vo.task.customfield;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class TaskCustomFieldUpdateVo {

    private String taskCustomFieldId;
    private String name;
    private String description;
    private Boolean membersCanAddOptions;
    private Integer maxDecimalPlaces;
    private Boolean required;
    private Boolean showOnCard;
}
