package co.jinear.core.model.request.task.customfield;

import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
public class TaskCustomFieldFilterRequest extends BaseRequest {

    @NotBlank
    private String taskCustomFieldId;

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> optionIds;

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> accountIds;

    @Nullable
    private Boolean booleanValue;

    @Nullable
    @Digits(integer = 15, fraction = 6)
    private BigDecimal numberFrom;

    @Nullable
    @Digits(integer = 15, fraction = 6)
    private BigDecimal numberTo;

    @Nullable
    private LocalDate dateFrom;

    @Nullable
    private LocalDate dateTo;
}
