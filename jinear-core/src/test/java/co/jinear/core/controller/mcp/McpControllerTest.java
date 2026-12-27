package co.jinear.core.controller.mcp;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.controller.advice.McpApiAdvice;
import co.jinear.core.manager.mcp.McpManager;
import co.jinear.core.manager.mcp.McpProtocolManager;
import co.jinear.core.manager.mcp.tool.McpTestTools;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcError;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.agent.AgentRetrieveService;
import co.jinear.core.system.agent.AgentTokenHelper;
import co.jinear.core.service.mcp.McpDiscoveryService;
import co.jinear.core.service.mcp.McpToolCallLogService;
import co.jinear.core.service.oauth.provider.OauthAccessTokenResolver;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.system.oauth.OauthTokenHelper;
import co.jinear.core.validator.mcp.McpEnabledValidator;
import co.jinear.core.validator.mcp.McpToolScopeValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class McpControllerTest extends BaseTest {

    private static final String MCP_URL = "/mcp";
    private static final String WWW_AUTHENTICATE = "WWW-Authenticate";
    private static final String RESOURCE_METADATA = "https://api.jinear.test/.well-known/oauth-protected-resource/mcp";
    private static final String EVERY_SCOPE = Arrays.stream(OauthScope.values())
            .map(OauthScope::getValue)
            .collect(Collectors.joining(" "));

    @Mock
    private McpToolCallLogService mcpToolCallLogService;

    @Mock
    private OauthTokenHelper oauthTokenHelper;

    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private McpProperties mcpProperties;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        mcpProperties = new McpProperties();
        mcpProperties.setEnabled(Boolean.TRUE);
        mcpProperties.setResourceUrl("https://api.jinear.test/mcp");
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl("https://api.jinear.test");
        List<McpTool> tools = List.of(
                McpTestTools.publicTool(),
                McpTestTools.readTool(),
                McpTestTools.writeTool(),
                McpTestTools.throwingTool(),
                McpTestTools.refusingTool(),
                McpTestTools.invalidRequestTool(),
                McpTestTools.explodingTool());
        McpToolRegistry mcpToolRegistry = new McpToolRegistry(tools);
        McpProtocolManager mcpProtocolManager = new McpProtocolManager(mcpToolRegistry, mcpToolCallLogService, McpToolFixtures.JSON_MAPPER,
                McpToolFixtures.VALIDATOR, McpTestTools.messageSourceLocalizer());
        McpDiscoveryService mcpDiscoveryService = new McpDiscoveryService(mcpProperties, oauthProperties);
        OauthAccessTokenResolver oauthAccessTokenResolver = new OauthAccessTokenResolver(oauthTokenHelper, oauthConnectionService, accountRetrieveService,
                new AgentTokenHelper(), Mockito.mock(AgentRetrieveService.class));
        McpToolScopeValidator mcpToolScopeValidator = new McpToolScopeValidator(mcpToolCallLogService, mcpDiscoveryService);
        McpEnabledValidator mcpEnabledValidator = new McpEnabledValidator(mcpProperties);
        McpManager mcpManager = new McpManager(mcpProtocolManager, mcpToolScopeValidator, mcpToolRegistry, oauthAccessTokenResolver, mcpEnabledValidator);
        McpController mcpController = new McpController(mcpManager);
        mockMvc = MockMvcBuilders.standaloneSetup(mcpController)
                .setControllerAdvice(new McpApiAdvice())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void should_challenge_an_unauthenticated_initialize_so_clients_can_discover_oauth() throws Exception {
        String body = """
                {"jsonrpc":"2.0","id":1,"method":"initialize",
                 "params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("error=\"invalid_token\"")))
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("resource_metadata=\"" + RESOURCE_METADATA + "\"")))
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("scope=\"" + EVERY_SCOPE + "\"")));
    }

    @Test
    void should_echo_the_client_protocol_version_on_initialize_when_the_server_speaks_it() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":1,"method":"initialize",
                 "params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.protocolVersion").value("2025-06-18"))
                .andExpect(jsonPath("$.result.serverInfo.name").value("jinear"))
                .andExpect(jsonPath("$.result.capabilities.tools").exists())
                .andExpect(jsonPath("$.result.instructions").isNotEmpty());
    }

    @Test
    void should_fall_back_to_the_preferred_version_on_initialize_for_an_unknown_one() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"1999-01-01"}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.result.protocolVersion").value(McpProtocolManager.PREFERRED_PROTOCOL_VERSION));
    }

    @Test
    void should_answer_a_ping_emptily() throws Exception {
        authenticateWith(Set.of("tasks:read"));

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"ping\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.result").isMap());
    }

    @Test
    void should_challenge_tools_list_without_a_credential() throws Exception {
        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("resource_metadata=\"" + RESOURCE_METADATA + "\"")));
    }

    @Test
    void should_list_the_tools_for_an_authenticated_caller() throws Exception {
        authenticateWith(Set.of("tasks:read"));

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.tools").isArray())
                .andExpect(jsonPath("$.result.tools[0].title").isNotEmpty())
                .andExpect(jsonPath("$.result.tools[0].annotations.readOnlyHint").exists());
    }

    @Test
    void should_run_a_tool_without_scopes_for_any_token() throws Exception {
        authenticateWith(Set.of());
        String body = """
                {"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"public_ping","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(false));
    }

    @Test
    void should_fail_an_unauthenticated_protected_call_with_a_challenge() throws Exception {
        String body = """
                {"jsonrpc":"2.0","id":4,"method":"tools/call","params":{"name":"read_something","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("error=\"invalid_token\"")))
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("resource_metadata=\"" + RESOURCE_METADATA + "\"")))
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("tasks:read")));
    }

    @Test
    void should_ask_a_token_missing_a_scope_to_step_up_while_keeping_what_was_granted() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":5,"method":"tools/call","params":{"name":"write_something","arguments":{"title":"x"}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("error=\"insufficient_scope\"")))
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("tasks:read")))
                .andExpect(header().string(WWW_AUTHENTICATE, containsString("tasks:write")))
                .andExpect(jsonPath("$.error").value("insufficient_scope"));
    }

    @Test
    void should_let_a_token_with_the_scope_through() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":6,"method":"tools/call","params":{"name":"read_something","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(false))
                .andExpect(jsonPath("$.result.structuredContent.accountId").value("account-1"));
    }

    @Test
    void should_answer_an_unknown_method_with_a_protocol_error() throws Exception {
        authenticateWith(Set.of("tasks:read"));

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"id\":8,\"method\":\"resources/list\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error.code").value(McpJsonRpcError.METHOD_NOT_FOUND));
    }

    @Test
    void should_answer_an_unknown_tool_with_a_protocol_error() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":9,"method":"tools/call","params":{"name":"no_such_tool","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error.code").value(McpJsonRpcError.INVALID_PARAMS));
    }

    @Test
    void should_answer_bad_arguments_with_a_tool_error_so_the_model_can_correct_them() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":10,"method":"tools/call","params":{"name":"bad_arguments","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").doesNotExist())
                .andExpect(jsonPath("$.result.isError").value(true))
                .andExpect(jsonPath("$.result.content[0].text", containsString("must look like a ULID")));
    }

    @Test
    void should_return_the_resolved_message_of_a_business_refusal_not_its_key() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":12,"method":"tools/call","params":{"name":"refuses","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(true))
                .andExpect(jsonPath("$.result.content[0].text").value(
                        "The request was refused: oldText must match the HTML from get_note exactly once, but it matched 2 times."));
    }

    @Test
    void should_return_the_resolved_message_of_an_invalid_request_not_the_generic_error() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":13,"method":"tools/call","params":{"name":"rejects_as_invalid","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(true))
                .andExpect(jsonPath("$.result.content[0].text").value(
                        "The request was refused: Sorting by board order needs exactly one task board."));
    }

    @Test
    void should_still_return_something_actionable_for_an_unexpected_failure() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                {"jsonrpc":"2.0","id":11,"method":"tools/call","params":{"name":"explodes","arguments":{}}}
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isError").value(true))
                .andExpect(jsonPath("$.result.content[0].text", not(containsString("database is on fire"))))
                .andExpect(jsonPath("$.result.content[0].text", containsString("could not be completed")));
    }

    @Test
    void should_answer_a_batch_with_an_array() throws Exception {
        authenticateWith(Set.of("tasks:read"));
        String body = """
                [{"jsonrpc":"2.0","id":1,"method":"ping"},
                 {"jsonrpc":"2.0","id":2,"method":"tools/list"}]
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].result.tools").isArray());
    }

    @Test
    void should_accept_a_notification_without_a_response_body() throws Exception {
        authenticateWith(Set.of("tasks:read"));

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));
    }

    @Test
    void should_challenge_an_unauthenticated_notification() throws Exception {
        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void should_refuse_the_whole_batch_when_any_call_in_it_needs_authorization() throws Exception {
        String body = """
                [{"jsonrpc":"2.0","id":1,"method":"ping"},
                 {"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"read_something","arguments":{}}}]
                """;

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void should_refuse_get_because_there_is_no_server_initiated_stream() throws Exception {
        mockMvc.perform(get(MCP_URL))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")));
    }

    @Test
    void should_end_the_non_existent_session_quietly_on_delete() throws Exception {
        mockMvc.perform(delete(MCP_URL))
                .andExpect(status().isNoContent());
    }

    @Test
    void should_hide_the_whole_endpoint_when_the_feature_is_off() throws Exception {
        mcpProperties.setEnabled(Boolean.FALSE);

        mockMvc.perform(post(MCP_URL).contentType(MediaType.APPLICATION_JSON).content("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"))
                .andExpect(status().isNotFound());
    }

    private void authenticateWith(Set<String> scopes) {
        OauthAccessTokenVo token = new OauthAccessTokenVo();
        token.setAccountId(McpToolFixtures.ACCOUNT_ID);
        token.setConnectionId("connection-1");
        token.setClientId("https://claude.ai/client.json");
        token.setScopes(scopes);
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority(RoleType.USER.getAuthority());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(McpToolFixtures.ACCOUNT_ID, null, List.of(authority));
        authentication.setDetails(token);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
