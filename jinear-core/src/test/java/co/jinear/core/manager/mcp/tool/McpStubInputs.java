package co.jinear.core.manager.mcp.tool;

import co.jinear.core.model.mcp.schema.McpField;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

public final class McpStubInputs {

    private McpStubInputs() {
    }

    public static class NoArguments {
    }

    @Getter
    @Setter
    public static class TitleOnly {

        @NotBlank
        @McpField("What to write.")
        private String title;
    }
}
