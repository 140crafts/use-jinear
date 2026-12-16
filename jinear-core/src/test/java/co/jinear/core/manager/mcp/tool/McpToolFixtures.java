package co.jinear.core.manager.mcp.tool;

import co.jinear.core.model.mcp.McpToolContext;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;

public final class McpToolFixtures {

    public static final String ACCOUNT_ID = "account-1";
    public static final JsonMapper JSON_MAPPER = JsonMapper.builderWithJackson2Defaults().build();
    public static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private McpToolFixtures() {
    }

    public static McpToolArguments arguments(String json) {
        JsonNode node = JSON_MAPPER.readTree(json);
        return McpToolArguments.of(node, JSON_MAPPER, VALIDATOR);
    }

    public static McpToolContext context(String... grantedScopes) {
        return McpToolContext.builder()
                .accountId(ACCOUNT_ID)
                .scopes(Set.of(grantedScopes))
                .build();
    }
}
