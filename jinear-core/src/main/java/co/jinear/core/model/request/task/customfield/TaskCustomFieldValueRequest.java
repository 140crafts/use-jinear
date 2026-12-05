package co.jinear.core.model.request.task.customfield;

import co.jinear.core.model.request.BaseRequest;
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
public class TaskCustomFieldValueRequest extends BaseRequest {

    @Nullable
    private String textValue;

    @Nullable
    private BigDecimal numberValue;

    @Nullable
    private LocalDate dateValue;

    @Nullable
    private Boolean booleanValue;

    @Nullable
    private List<String> optionIds;

    @Nullable
    private List<String> accountIds;
}
