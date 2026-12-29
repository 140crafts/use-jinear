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
public class McpCustomFieldFilterInput {

    @NotBlank
    @McpField(value = "Custom field id, from the customFields of the project in get_context. A TEXT field cannot be a filter.", hint = "Call get_context to find it.")
    private String fieldId;

    @McpField("SELECT field: tasks that have any of these option ids.")
    private List<String> optionIds;

    @McpField("MEMBER field: tasks that have any of these account ids.")
    private List<String> accountIds;

    @McpField("CHECKBOX field: true for checked tasks, false for tasks that are not checked or never had a value.")
    private Boolean checked;

    @McpField("NUMBER field: lowest number, included.")
    private BigDecimal numberFrom;

    @McpField("NUMBER field: highest number, included.")
    private BigDecimal numberTo;

    @McpField("DATE field: first date, included, as YYYY-MM-DD.")
    private LocalDate dateFrom;

    @McpField("DATE field: last date, included, as YYYY-MM-DD.")
    private LocalDate dateTo;
}
