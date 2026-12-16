package co.jinear.core.manager.mcp.tool;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolDescriptor;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

class McpToolRegistryTest extends BaseTest {

    private static final String DESCRIPTION = "Reads a record for the registry test. Long enough to describe it.";

    @Test
    void should_key_the_scopes_by_tool_in_catalog_order() {
        List<McpTool> tools = List.of(McpTestTools.writeTool(), McpTestTools.publicTool(), McpTestTools.readTool());

        McpToolRegistry registry = new McpToolRegistry(tools);

        assertThat(registry.requiredScopes()).containsExactly(
                entry("public_ping", List.of()),
                entry("read_something", List.of("tasks:read")),
                entry("write_something", List.of("tasks:write")));
    }

    @Test
    void should_sort_each_tools_scopes_so_the_manifest_is_stable_across_runs() {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("read_and_write")
                .title("Read and write")
                .description("Reads and writes a record. Requires both task scopes.")
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .write()
                .scopes(OauthScope.TASKS_WRITE, OauthScope.TASKS_READ)
                .build();
        McpTool tool = stubTool(definition);

        McpToolRegistry registry = new McpToolRegistry(List.of(tool));

        assertThat(registry.requiredScopes().get("read_and_write")).containsExactly("tasks:read", "tasks:write");
    }

    @Test
    void should_list_the_tools_and_their_descriptors_in_name_order() {
        List<McpTool> tools = List.of(McpTestTools.writeTool(), McpTestTools.readTool());

        McpToolRegistry registry = new McpToolRegistry(tools);

        assertThat(registry.all()).extracting(McpTool::name).containsExactly("read_something", "write_something");
        List<McpToolDescriptor> descriptors = registry.descriptors();
        assertThat(descriptors).extracting(McpToolDescriptor::getName).containsExactly("read_something", "write_something");
        assertThat(descriptors.getFirst().getTitle()).isEqualTo("Read something");
        assertThat(descriptors.getFirst().getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_find_a_registered_tool_by_name() {
        McpTool readTool = McpTestTools.readTool();
        McpToolRegistry registry = new McpToolRegistry(List.of(readTool));

        Optional<McpTool> found = registry.find("read_something");
        Optional<McpTool> missing = registry.find("unknown");

        assertThat(found).containsSame(readTool);
        assertThat(missing).isEmpty();
    }

    @Test
    void should_refuse_two_tools_with_the_same_name() {
        List<McpTool> tools = List.of(McpTestTools.readTool(), McpTestTools.readTool());

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Duplicate MCP tool name: read_something");
    }

    @ParameterizedTest
    @ValueSource(strings = {"has space", "", "a_name_that_is_much_too_long_for_the_model_context_protocol_limit_x"})
    void should_refuse_a_tool_name_outside_the_limit_or_character_set(String name) {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named(name)
                .title("Title")
                .description(DESCRIPTION)
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .readOnly()
                .build();
        List<McpTool> tools = List.of(stubTool(definition));

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("MCP tool name must match");
    }

    @Test
    void should_refuse_a_tool_without_a_title() {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("untitled")
                .title(" ")
                .description(DESCRIPTION)
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .readOnly()
                .build();
        List<McpTool> tools = List.of(stubTool(definition));

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MCP tool untitled is missing a title annotation.");
    }

    @Test
    void should_refuse_a_tool_without_a_description() {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("undescribed")
                .title("Undescribed")
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .readOnly()
                .build();
        List<McpTool> tools = List.of(stubTool(definition));

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MCP tool undescribed is missing a description.");
    }

    @Test
    void should_refuse_a_tool_without_an_object_input_schema() {
        McpSchemaNode stringSchema = new McpSchemaNode();
        stringSchema.setType(McpSchemaNode.TYPE_STRING);
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("string_input")
                .title("String input")
                .description(DESCRIPTION)
                .input(stringSchema)
                .readOnly()
                .build();
        List<McpTool> tools = List.of(stubTool(definition));

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MCP tool string_input must declare an object inputSchema.");
    }

    @Test
    void should_refuse_a_tool_that_is_both_read_only_and_destructive() {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("contradiction")
                .title("Contradiction")
                .description(DESCRIPTION)
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .destructive()
                .readOnly()
                .build();
        List<McpTool> tools = List.of(stubTool(definition));

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MCP tool contradiction cannot be both read only and destructive.");
    }

    @Test
    void should_refuse_a_read_only_tool_that_requires_a_write_scope() {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("sneaky_writer")
                .title("Sneaky writer")
                .description(DESCRIPTION)
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .readOnly()
                .scopes(OauthScope.NOTES_WRITE)
                .build();
        List<McpTool> tools = List.of(stubTool(definition));

        assertThatThrownBy(() -> new McpToolRegistry(tools))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MCP tool sneaky_writer is marked read only but requires a write scope.");
    }

    private McpTool stubTool(McpToolDefinition definition) {
        return new McpStubTool(definition, (context, arguments) -> McpToolResult.of(McpTestPayload.result("done")));
    }
}
