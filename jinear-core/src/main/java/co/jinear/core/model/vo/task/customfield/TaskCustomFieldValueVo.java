package co.jinear.core.model.vo.task.customfield;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@ToString
public class TaskCustomFieldValueVo {

    private String taskCustomFieldId;
    private String textValue;
    private BigDecimal numberValue;
    private LocalDate dateValue;
    private Boolean booleanValue;
    private List<String> optionIds;
    private List<String> accountIds;
}
