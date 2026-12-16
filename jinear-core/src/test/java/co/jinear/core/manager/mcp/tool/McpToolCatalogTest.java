package co.jinear.core.manager.mcp.tool;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolAnnotations;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolCatalogTest extends BaseTest {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_.-]{1,64}$");

    private static final List<String> INSTRUCTION_SHAPED = List.of(
            "ignore previous",
            "ignore all previous",
            "you must always",
            "do not call",
            "always prefer this tool",
            "instead of any other tool",
            "system prompt",
            "disregard");

    static Stream<McpTool> catalog() {
        return McpRealCatalog.tools().stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_carry_a_title_on_every_tool(McpTool tool) {
        String title = tool.definition().title();

        assertThat(title).as("tool %s must carry a title annotation", tool.name()).isNotBlank();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_fit_every_tool_name_in_the_limit_and_character_set(McpTool tool) {
        boolean matches = NAME_PATTERN.matcher(tool.name()).matches();

        assertThat(matches).as("tool name %s must match %s", tool.name(), NAME_PATTERN.pattern()).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_describe_what_every_tool_does_at_some_length(McpTool tool) {
        String description = tool.definition().getDescription();

        assertThat(description)
                .as("tool %s needs a description a model can act on", tool.name())
                .isNotBlank()
                .hasSizeGreaterThan(40);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_not_instruct_the_model_in_any_description(McpTool tool) {
        String description = tool.definition().getDescription().toLowerCase(Locale.ROOT);

        INSTRUCTION_SHAPED.forEach(phrase -> assertThat(description)
                .as("tool %s describes behaviour instead of function", tool.name())
                .doesNotContain(phrase));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_declare_an_object_input_schema_on_every_tool(McpTool tool) {
        McpSchemaNode schema = tool.definition().getInputSchema();

        assertThat(schema).as("tool %s must declare an inputSchema", tool.name()).isNotNull();
        assertThat(schema.getType()).isEqualTo(McpSchemaNode.TYPE_OBJECT);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_describe_every_schema_property(McpTool tool) {
        Map<String, McpSchemaNode> properties = tool.definition().getInputSchema().getProperties();

        properties.forEach((field, property) -> assertThat(property.getDescription())
                .as("tool %s, argument %s needs a description", tool.name(), field)
                .isNotBlank());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_never_mark_a_tool_both_read_only_and_destructive(McpTool tool) {
        McpToolAnnotations annotations = tool.definition().getAnnotations();

        boolean both = annotations.isReadOnlyHint() && annotations.isDestructiveHint();

        assertThat(both).as("tool %s cannot be both", tool.name()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_never_ask_for_a_write_scope_on_a_read_only_tool(McpTool tool) {
        McpToolDefinition definition = tool.definition();

        boolean readOnly = definition.getAnnotations().isReadOnlyHint();

        assertThat(definition.getRequiredScopes())
                .as("read only tool %s must not require a write scope", tool.name())
                .noneMatch(scope -> readOnly && scope.getValue().endsWith(":write"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("catalog")
    void should_mark_every_tool_closed_world(McpTool tool) {
        boolean openWorld = tool.definition().getAnnotations().isOpenWorldHint();

        assertThat(openWorld).as("tool %s only touches this instance", tool.name()).isFalse();
    }

    @Test
    void should_keep_tool_names_unique() {
        List<String> names = McpRealCatalog.tools().stream().map(McpTool::name).toList();

        assertThat(names).doesNotHaveDuplicates();
    }

    @Test
    void should_keep_read_and_write_in_separate_tools() {
        List<McpTool> tools = McpRealCatalog.tools();

        tools.forEach(tool -> {
            Set<OauthScope> scopes = tool.definition().getRequiredScopes();
            boolean reads = scopes.stream().anyMatch(scope -> scope.getValue().endsWith(":read"));
            boolean writes = scopes.stream().anyMatch(scope -> scope.getValue().endsWith(":write"));
            boolean mixedAndReadOnly = reads && writes && tool.definition().getAnnotations().isReadOnlyHint();
            assertThat(mixedAndReadOnly).as("tool %s mixes read and write scopes", tool.name()).isFalse();
        });
    }

    @Test
    void should_use_every_advertised_scope() {
        List<OauthScope> used = McpRealCatalog.tools().stream()
                .flatMap(tool -> tool.definition().getRequiredScopes().stream())
                .distinct()
                .toList();

        Stream.of(OauthScope.values())
                .filter(scope -> scope != OauthScope.OFFLINE_ACCESS)
                .forEach(scope -> assertThat(used).as("scope %s is advertised but no tool requires it", scope.getValue()).contains(scope));
    }

    @Test
    void should_include_the_standard_search_and_fetch_pair() {
        List<String> names = McpRealCatalog.tools().stream().map(McpTool::name).toList();

        assertThat(names).contains("search", "fetch");
    }
}
