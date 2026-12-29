package co.jinear.core.model.dto.task.quickfilter;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@ToString
public class TaskQuickFilterCustomFieldFilterDto {

    private String taskCustomFieldId;
    private List<String> optionIds;
    private List<String> accountIds;
    private Boolean accountsIncludeCurrentAccount;
    @Nullable
    private Boolean booleanValue;
    @Nullable
    private BigDecimal numberFrom;
    @Nullable
    private BigDecimal numberTo;
    @Nullable
    private LocalDate dateFrom;
    @Nullable
    private LocalDate dateTo;
}
