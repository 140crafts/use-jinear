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
public class TaskCustomFieldFilterVo {

    private String taskCustomFieldId;
    private List<String> optionIds;
    private List<String> accountIds;
    private Boolean booleanValue;
    private BigDecimal numberFrom;
    private BigDecimal numberTo;
    private LocalDate dateFrom;
    private LocalDate dateTo;
}
