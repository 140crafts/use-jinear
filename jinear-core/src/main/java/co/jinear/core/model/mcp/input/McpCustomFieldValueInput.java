package co.jinear.core.model.mcp.input;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class McpCustomFieldValueInput {

    @NotBlank
    @McpField(value = "Custom field id, from the customFields of the project in get_context.", hint = "Call get_context to find it.")
    private String fieldId;

    @McpField("Value of a TEXT field, up to 1024 characters.")
    private String text;

    @McpField("Value of a NUMBER field, with up to maxDecimalPlaces decimals.")
    private BigDecimal number;

    @McpField("Value of a DATE field, as YYYY-MM-DD.")
    private LocalDate date;

    @McpField("Value of a CHECKBOX field.")
    private Boolean checked;

    @McpField("Option ids of a SELECT field, from its activeOptions in get_context. One id unless allowMultipleValues is true.")
    private List<String> optionIds;

    @McpField("Account ids of a MEMBER field. Each one must be a member of the task's project. One id unless allowMultipleValues is true.")
    private List<String> accountIds;
}
