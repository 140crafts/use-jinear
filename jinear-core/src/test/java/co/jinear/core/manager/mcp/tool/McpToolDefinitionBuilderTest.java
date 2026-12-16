package co.jinear.core.manager.mcp.tool;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolAnnotations;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolDefinitionBuilderTest extends BaseTest {

    @Test
    void should_build_the_definition_with_every_given_part() {
        McpSchemaNode input = McpSchemaGenerator.forInput(McpStubInputs.TitleOnly.class);
        McpSchemaNode output = McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class);

        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("write_something")
                .title("Write something")
                .description("Writes a record.")
                .input(input)
                .output(output)
                .write()
                .scopes(OauthScope.TASKS_WRITE, OauthScope.TASKS_READ, OauthScope.TASKS_WRITE)
                .build();

        assertThat(definition.getName()).isEqualTo("write_something");
        assertThat(definition.title()).isEqualTo("Write something");
        assertThat(definition.getDescription()).isEqualTo("Writes a record.");
        assertThat(definition.getInputSchema()).isSameAs(input);
        assertThat(definition.getOutputSchema()).isSameAs(output);
        assertThat(definition.getRequiredScopes()).containsExactlyInAnyOrder(OauthScope.TASKS_READ, OauthScope.TASKS_WRITE);
    }

    @Test
    void should_mark_a_read_only_tool_idempotent_and_closed_world() {
        McpToolDefinition definition = McpToolDefinitionBuilder.named("read").readOnly().build();

        McpToolAnnotations annotations = definition.getAnnotations();
        assertThat(annotations.isReadOnlyHint()).isTrue();
        assertThat(annotations.isIdempotentHint()).isTrue();
        assertThat(annotations.isDestructiveHint()).isFalse();
        assertThat(annotations.isOpenWorldHint()).isFalse();
    }

    @Test
    void should_mark_a_write_tool_neither_read_only_nor_destructive_nor_idempotent() {
        McpToolDefinition definition = McpToolDefinitionBuilder.named("write").write().build();

        McpToolAnnotations annotations = definition.getAnnotations();
        assertThat(annotations.isReadOnlyHint()).isFalse();
        assertThat(annotations.isDestructiveHint()).isFalse();
        assertThat(annotations.isIdempotentHint()).isFalse();
        assertThat(annotations.isOpenWorldHint()).isFalse();
    }

    @Test
    void should_mark_a_destructive_tool_not_read_only() {
        McpToolDefinition definition = McpToolDefinitionBuilder.named("delete").destructive().idempotent().build();

        McpToolAnnotations annotations = definition.getAnnotations();
        assertThat(annotations.isReadOnlyHint()).isFalse();
        assertThat(annotations.isDestructiveHint()).isTrue();
        assertThat(annotations.isIdempotentHint()).isTrue();
    }

    @Test
    void should_clear_the_destructive_hint_when_write_follows_destructive() {
        McpToolDefinition definition = McpToolDefinitionBuilder.named("update").destructive().write().build();

        McpToolAnnotations annotations = definition.getAnnotations();
        assertThat(annotations.isDestructiveHint()).isFalse();
        assertThat(annotations.isReadOnlyHint()).isFalse();
    }

    @Test
    void should_require_no_scope_when_none_is_given() {
        McpToolDefinition definition = McpToolDefinitionBuilder.named("public").readOnly().build();

        assertThat(definition.getRequiredScopes()).isEmpty();
    }
}
