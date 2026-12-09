package co.jinear.core.manager.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.note.NoteEditRejectedException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.manager.mcp.tool.McpStubInputs;
import co.jinear.core.manager.mcp.tool.McpStubTool;
import co.jinear.core.manager.mcp.tool.McpTestTools;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolDefinitionBuilder;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.jsonrpc.McpEmptyResult;
import co.jinear.core.model.mcp.jsonrpc.McpInitializeResult;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcError;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcRequest;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcResponse;
import co.jinear.core.model.mcp.jsonrpc.McpToolCallResult;
import co.jinear.core.model.mcp.jsonrpc.McpToolsListResult;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.view.McpToolPayload;
import co.jinear.core.model.mcp.McpToolDescriptor;
import co.jinear.core.service.mcp.McpToolCallLogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class McpProtocolManagerTest extends BaseTest {

    @Mock
    private McpToolCallLogService mcpToolCallLogService;

    private McpProtocolManager mcpProtocolManager;

    private McpToolContext context;

    @BeforeEach
    void setUp() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        List<McpTool> tools = List.of(
                McpTestTools.publicTool(),
                McpTestTools.readTool(),
                McpTestTools.throwingTool(),
                McpTestTools.refusingTool(),
                McpTestTools.invalidRequestTool(),
                McpTestTools.explodingTool(),
                throwingTool("hidden_record", new NoAccessException()),
                throwingTool("missing_record", new NotFoundException()),
                errorResultTool());
        McpToolRegistry mcpToolRegistry = new McpToolRegistry(tools);
        mcpProtocolManager = new McpProtocolManager(mcpToolRegistry, mcpToolCallLogService, McpToolFixtures.JSON_MAPPER,
                McpToolFixtures.VALIDATOR, McpTestTools.messageSourceLocalizer());
        context = McpToolFixtures.context("tasks:read");
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void should_keep_the_server_instructions_inside_the_five_hundred_and_twelve_character_limit() {
        String instructions = (String) ReflectionTestUtils.getField(McpProtocolManager.class, "INSTRUCTIONS");

        assertThat(instructions).isNotNull();
        assertThat(instructions.length()).isLessThanOrEqualTo(512);
    }

    @Test
    void should_report_an_invalid_request_when_the_method_is_missing() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":1}");

        McpJsonRpcResponse response = handle(request);

        assertThat(response.getError().getCode()).isEqualTo(McpJsonRpcError.INVALID_REQUEST);
        assertThat(response.getError().getMessage()).isEqualTo("Missing method.");
        assertThat(response.getId().asInt()).isEqualTo(1);
    }

    @Test
    void should_answer_nothing_to_a_notification() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}");

        Optional<McpJsonRpcResponse> response = mcpProtocolManager.handle(request, context);

        assertThat(response).isEmpty();
        verifyNoInteractions(mcpToolCallLogService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2025-11-25", "2025-06-18", "2025-03-26"})
    void should_echo_a_protocol_version_the_server_speaks(String protocolVersion) {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"" + protocolVersion + "\"}}");

        McpJsonRpcResponse response = handle(request);

        McpInitializeResult result = (McpInitializeResult) response.getResult();
        assertThat(result.getProtocolVersion()).isEqualTo(protocolVersion);
    }

    @Test
    void should_fall_back_to_the_preferred_protocol_version_for_an_unknown_one() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"1999-01-01\"}}");

        McpJsonRpcResponse response = handle(request);

        McpInitializeResult result = (McpInitializeResult) response.getResult();
        assertThat(result.getProtocolVersion()).isEqualTo(McpProtocolManager.PREFERRED_PROTOCOL_VERSION);
    }

    @Test
    void should_describe_the_server_and_its_static_tool_list_on_initialize() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\"}}");

        McpJsonRpcResponse response = handle(request);

        McpInitializeResult result = (McpInitializeResult) response.getResult();
        assertThat(result.getServerInfo().getName()).isEqualTo("jinear");
        assertThat(result.getServerInfo().getTitle()).isEqualTo("Jinear");
        assertThat(result.getServerInfo().getVersion()).isEqualTo("1.0.0");
        assertThat(result.getCapabilities().getTools().isListChanged()).isFalse();
        assertThat(result.getInstructions()).startsWith("Jinear holds a person's tasks");
    }

    @Test
    void should_answer_a_ping_emptily() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"ping\"}");

        McpJsonRpcResponse response = handle(request);

        assertThat(response.getResult()).isInstanceOf(McpEmptyResult.class);
        assertThat(response.getId().asInt()).isEqualTo(7);
    }

    @Test
    void should_list_every_registered_tool() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}");

        McpJsonRpcResponse response = handle(request);

        McpToolsListResult result = (McpToolsListResult) response.getResult();
        assertThat(result.getTools()).extracting(McpToolDescriptor::getName)
                .contains("public_ping", "read_something", "explodes")
                .hasSize(9);
    }

    @Test
    void should_report_method_not_found_for_an_unknown_method() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":8,\"method\":\"resources/list\"}");

        McpJsonRpcResponse response = handle(request);

        assertThat(response.getError().getCode()).isEqualTo(McpJsonRpcError.METHOD_NOT_FOUND);
        assertThat(response.getError().getMessage()).isEqualTo("Unknown method: resources/list");
    }

    @Test
    void should_report_invalid_params_when_the_tool_name_is_missing() {
        McpJsonRpcRequest request = request("{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"tools/call\",\"params\":{\"arguments\":{}}}");

        McpJsonRpcResponse response = handle(request);

        assertThat(response.getError().getCode()).isEqualTo(McpJsonRpcError.INVALID_PARAMS);
        assertThat(response.getError().getMessage()).isEqualTo("tools/call requires a tool name.");
        verifyNoInteractions(mcpToolCallLogService);
    }

    @Test
    void should_report_invalid_params_for_an_unknown_tool() {
        McpJsonRpcRequest request = request(toolCall("no_such_tool"));

        McpJsonRpcResponse response = handle(request);

        assertThat(response.getError().getCode()).isEqualTo(McpJsonRpcError.INVALID_PARAMS);
        assertThat(response.getError().getMessage()).isEqualTo("Unknown tool: no_such_tool");
        verifyNoInteractions(mcpToolCallLogService);
    }

    @Test
    void should_recognise_a_tool_call_and_read_its_tool_name() {
        McpJsonRpcRequest call = request(toolCall("read_something"));
        McpJsonRpcRequest ping = request("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");
        McpJsonRpcRequest callWithoutParams = request("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\"}");

        boolean callIsToolCall = mcpProtocolManager.isToolCall(call);
        boolean pingIsToolCall = mcpProtocolManager.isToolCall(ping);
        String toolName = mcpProtocolManager.toolNameOf(call);
        String missingToolName = mcpProtocolManager.toolNameOf(callWithoutParams);

        assertThat(callIsToolCall).isTrue();
        assertThat(pingIsToolCall).isFalse();
        assertThat(toolName).isEqualTo("read_something");
        assertThat(missingToolName).isNull();
    }

    @Test
    void should_return_the_structured_payload_as_text_too_and_log_the_outcome() {
        McpJsonRpcRequest request = request(toolCall("read_something"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        String serialized = McpToolFixtures.JSON_MAPPER.writeValueAsString(result);
        String text = result.getContent().getFirst().getText();
        assertThat(result.isError()).isFalse();
        assertThat(text).contains("\"accountId\":\"account-1\"");
        assertThat(result.getStructuredContent()).isInstanceOf(McpToolPayload.class);
        verify(mcpToolCallLogService).recordOutcome(eq(context), eq("read_something"), eq(false), isNull(), anyLong(), eq(serialized.length()));
    }

    @Test
    void should_resolve_the_message_of_an_error_result_and_log_it_as_a_tool_error() {
        McpJsonRpcRequest request = request(toolCall("returns_error"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        assertThat(result.isError()).isTrue();
        assertThat(result.getStructuredContent()).isNull();
        assertThat(result.getContent().getFirst().getText()).isEqualTo("Supply either workspaceId or username. Call list_workspaces to see both.");
        verify(mcpToolCallLogService).recordOutcome(eq(context), eq("returns_error"), eq(true), isNull(), anyLong(), any(Integer.class));
    }

    @Test
    void should_turn_a_tool_exception_into_a_tool_error_so_the_model_can_correct_it() {
        McpJsonRpcRequest request = request(toolCall("bad_arguments"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        assertThat(response.getError()).isNull();
        assertThat(result.isError()).isTrue();
        assertThat(result.getContent().getFirst().getText()).contains("must look like a ULID");
        verify(mcpToolCallLogService).recordOutcome(eq(context), eq("bad_arguments"), eq(true), eq("invalid_argument"), anyLong(), eq(0));
    }

    @Test
    void should_return_the_resolved_message_of_a_business_refusal() {
        McpJsonRpcRequest request = request(toolCall("refuses"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        assertThat(result.isError()).isTrue();
        assertThat(result.getContent().getFirst().getText())
                .isEqualTo("The request was refused: oldText must match the HTML from get_note exactly once, but it matched 2 times.");
        verify(mcpToolCallLogService).recordFailure(eq(context), eq("refuses"), any(NoteEditRejectedException.class), anyLong());
    }

    @Test
    void should_return_the_resolved_message_of_an_invalid_request() {
        McpJsonRpcRequest request = request(toolCall("rejects_as_invalid"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        assertThat(result.getContent().getFirst().getText())
                .isEqualTo("The request was refused: Sorting by board order needs exactly one task board.");
        verify(mcpToolCallLogService).recordFailure(eq(context), eq("rejects_as_invalid"), any(NotValidException.class), anyLong());
    }

    @Test
    void should_report_no_access_without_details() {
        McpJsonRpcRequest request = request(toolCall("hidden_record"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        assertThat(result.getContent().getFirst().getText()).isEqualTo("You do not have access to that resource in this workspace.");
        verify(mcpToolCallLogService).recordFailure(eq(context), eq("hidden_record"), any(NoAccessException.class), anyLong());
    }

    @Test
    void should_report_a_missing_record_without_details() {
        McpJsonRpcRequest request = request(toolCall("missing_record"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        assertThat(result.getContent().getFirst().getText()).isEqualTo("No such record. Check the id and try again.");
    }

    @Test
    void should_hide_an_unexpected_failure_behind_an_error_reference() {
        McpJsonRpcRequest request = request(toolCall("explodes"));

        McpJsonRpcResponse response = handle(request);

        McpToolCallResult result = (McpToolCallResult) response.getResult();
        String text = result.getContent().getFirst().getText();
        assertThat(result.isError()).isTrue();
        assertThat(text).doesNotContain("database is on fire");
        assertThat(text).containsPattern("could not be completed.*Error reference: [0-9a-f-]{36}\\.");
        ArgumentCaptor<RuntimeException> exceptionCaptor = ArgumentCaptor.forClass(RuntimeException.class);
        verify(mcpToolCallLogService).recordFailure(eq(context), eq("explodes"), exceptionCaptor.capture(), anyLong());
        assertThat(exceptionCaptor.getValue()).isInstanceOf(IllegalStateException.class);
    }

    private McpJsonRpcResponse handle(McpJsonRpcRequest request) {
        Optional<McpJsonRpcResponse> response = mcpProtocolManager.handle(request, context);
        assertThat(response).isPresent();
        return response.get();
    }

    private McpJsonRpcRequest request(String json) {
        JsonNode node = McpToolFixtures.JSON_MAPPER.readTree(json);
        return McpToolFixtures.JSON_MAPPER.treeToValue(node, McpJsonRpcRequest.class);
    }

    private String toolCall(String toolName) {
        return "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"" + toolName + "\",\"arguments\":{}}}";
    }

    private McpTool throwingTool(String name, RuntimeException exception) {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named(name)
                .title(name)
                .description("Throws a fixed exception for the protocol test.")
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .readOnly()
                .scopes(OauthScope.TASKS_READ)
                .build();
        return new McpStubTool(definition, (toolContext, arguments) -> {
            throw exception;
        });
    }

    private McpTool errorResultTool() {
        McpToolDefinition definition = McpToolDefinitionBuilder
                .named("returns_error")
                .title("Returns error")
                .description("Returns an error result for the protocol test.")
                .input(McpSchemaGenerator.forInput(McpStubInputs.NoArguments.class))
                .readOnly()
                .scopes(OauthScope.TASKS_READ)
                .build();
        return new McpStubTool(definition, (toolContext, arguments) -> McpToolResult.error("mcp.error.workspace.identifier-required"));
    }
}
