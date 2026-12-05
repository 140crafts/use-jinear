package co.jinear.core.model.dto.task.customfield;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskCustomFieldValueDto extends BaseDto {

    private String taskCustomFieldValueId;
    private String taskId;
    private String taskCustomFieldId;
    @Nullable
    private String textValue;
    @Nullable
    private BigDecimal numberValue;
    @Nullable
    private LocalDate dateValue;
    @Nullable
    private Boolean booleanValue;
    @Nullable
    private String optionId;
    @Nullable
    private String accountId;
    @Nullable
    private TaskCustomFieldOptionDto option;
    @Nullable
    private PlainAccountProfileDto account;
}
