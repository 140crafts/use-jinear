package co.jinear.core.manager.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.mcp.McpAuthChallengeException;
import co.jinear.core.exception.mcp.McpDisabledException;
import co.jinear.core.manager.mcp.tool.McpTestTools;
import co.jinear.core.manager.mcp.tool.McpTool;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.mcp.tool.McpToolRegistry;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.jsonrpc.McpEmptyResult;
import co.jinear.core.model.mcp.jsonrpc.McpExchange;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcRequest;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcRequestBatch;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcResponse;
import co.jinear.core.model.mcp.jsonrpc.McpJsonRpcResponseBatch;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.oauth.provider.OauthAccessTokenResolver;
import co.jinear.core.validator.mcp.McpEnabledValidator;
import co.jinear.core.validator.mcp.McpToolScopeValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import tools.jackson.databind.node.IntNode;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpManagerTest extends BaseTest {

    private static final Set<String> GRANTED_SCOPES = Set.of("tasks:read");

    @Mock
    private McpProtocolManager mcpProtocolManager;

    @Mock
    private McpToolScopeValidator mcpToolScopeValidator;

    @Mock
    private McpToolRegistry mcpToolRegistry;

    @Mock
    private OauthAccessTokenResolver oauthAccessTokenResolver;

    @Mock
    private McpEnabledValidator mcpEnabledValidator;

    private McpManager mcpManager;

    @BeforeEach
    void setUp() {
        mcpManager = new McpManager(mcpProtocolManager, mcpToolScopeValidator, mcpToolRegistry, oauthAccessTokenResolver, mcpEnabledValidator);
    }

    @Test
    void should_refuse_every_request_when_mcp_is_disabled() {
        McpJsonRpcRequestBatch batch = single(request(1, "ping"));
        doThrow(new McpDisabledException()).when(mcpEnabledValidator).validateMcpIsEnabled();

        assertThatThrownBy(() -> mcpManager.handle(batch)).isInstanceOf(McpDisabledException.class);

        verifyNoInteractions(oauthAccessTokenResolver, mcpToolScopeValidator, mcpProtocolManager, mcpToolRegistry);
    }

    @Test
    void should_challenge_a_request_without_token() {
        McpJsonRpcRequestBatch batch = single(request(1, "initialize"));
        Optional<OauthAccessTokenVo> noToken = Optional.empty();
        McpAuthChallengeException challenge = new McpAuthChallengeException("invalid_token", "Authentication is required.", "Bearer", false);
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(noToken);
        doThrow(challenge).when(mcpToolScopeValidator).validateAuthenticated(noToken);

        assertThatThrownBy(() -> mcpManager.handle(batch)).isSameAs(challenge);

        verifyNoInteractions(mcpProtocolManager, mcpToolRegistry);
    }

    @Test
    void should_answer_one_response_for_one_message_after_the_checks() {
        McpJsonRpcRequest ping = request(7, "ping");
        McpJsonRpcRequestBatch batch = single(ping);
        OauthAccessTokenVo token = token();
        Optional<OauthAccessTokenVo> currentToken = Optional.of(token);
        McpJsonRpcResponse response = McpJsonRpcResponse.success(ping.getId(), new McpEmptyResult());
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(currentToken);
        when(mcpProtocolManager.isToolCall(ping)).thenReturn(false);
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class))).thenReturn(Optional.of(response));

        McpExchange exchange = mcpManager.handle(batch);

        assertThat(exchange.isAccepted()).isFalse();
        assertThat(exchange.getBody()).isSameAs(response);
        InOrder inOrder = inOrder(mcpEnabledValidator, oauthAccessTokenResolver, mcpToolScopeValidator, mcpProtocolManager);
        inOrder.verify(mcpEnabledValidator).validateMcpIsEnabled();
        inOrder.verify(oauthAccessTokenResolver).currentAccessToken();
        inOrder.verify(mcpToolScopeValidator).validateAuthenticated(currentToken);
        inOrder.verify(mcpProtocolManager).isToolCall(ping);
        inOrder.verify(mcpProtocolManager).handle(any(McpJsonRpcRequest.class), any(McpToolContext.class));
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_pass_the_token_identity_into_the_tool_context() {
        McpJsonRpcRequest ping = request(1, "ping");
        McpJsonRpcRequestBatch batch = single(ping);
        OauthAccessTokenVo token = token();
        McpJsonRpcResponse response = McpJsonRpcResponse.success(ping.getId(), new McpEmptyResult());
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token));
        when(mcpProtocolManager.isToolCall(ping)).thenReturn(false);
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class))).thenReturn(Optional.of(response));

        mcpManager.handle(batch);

        ArgumentCaptor<McpToolContext> contextCaptor = ArgumentCaptor.forClass(McpToolContext.class);
        verify(mcpProtocolManager).handle(any(McpJsonRpcRequest.class), contextCaptor.capture());
        McpToolContext context = contextCaptor.getValue();
        assertThat(context.getAccountId()).isEqualTo(McpToolFixtures.ACCOUNT_ID);
        assertThat(context.getConnectionId()).isEqualTo("connection-1");
        assertThat(context.getClientId()).isEqualTo("https://claude.ai/client.json");
        assertThat(context.getScopes()).isEqualTo(GRANTED_SCOPES);
        assertThat(context.getWorkspaceId()).isNull();
    }

    @Test
    void should_answer_an_array_for_a_batch() {
        McpJsonRpcRequest ping = request(1, "ping");
        McpJsonRpcRequest list = request(2, "tools/list");
        McpJsonRpcRequestBatch batch = new McpJsonRpcRequestBatch(List.of(ping, list), true);
        McpJsonRpcResponse pingResponse = McpJsonRpcResponse.success(ping.getId(), new McpEmptyResult());
        McpJsonRpcResponse listResponse = McpJsonRpcResponse.success(list.getId(), new McpEmptyResult());
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token()));
        when(mcpProtocolManager.isToolCall(any(McpJsonRpcRequest.class))).thenReturn(false);
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class)))
                .thenReturn(Optional.of(pingResponse), Optional.of(listResponse));

        McpExchange exchange = mcpManager.handle(batch);

        assertThat(exchange.getBody()).isInstanceOf(McpJsonRpcResponseBatch.class);
        McpJsonRpcResponseBatch body = (McpJsonRpcResponseBatch) exchange.getBody();
        assertThat(body.getResponses()).containsExactly(pingResponse, listResponse);
    }

    @Test
    void should_accept_without_body_when_no_message_needs_a_response() {
        McpJsonRpcRequest notification = request(null, "notifications/initialized");
        McpJsonRpcRequestBatch batch = single(notification);
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token()));
        when(mcpProtocolManager.isToolCall(notification)).thenReturn(false);
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class))).thenReturn(Optional.empty());

        McpExchange exchange = mcpManager.handle(batch);

        assertThat(exchange.isAccepted()).isTrue();
        assertThat(exchange.getBody()).isNull();
    }

    @Test
    void should_check_the_scopes_of_a_known_tool_before_it_runs() {
        McpJsonRpcRequest call = request(1, "tools/call");
        McpJsonRpcRequestBatch batch = single(call);
        OauthAccessTokenVo token = token();
        McpTool readTool = McpTestTools.readTool();
        McpJsonRpcResponse response = McpJsonRpcResponse.success(call.getId(), new McpEmptyResult());
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token));
        when(mcpProtocolManager.isToolCall(call)).thenReturn(true);
        when(mcpProtocolManager.toolNameOf(call)).thenReturn("read_something");
        when(mcpToolRegistry.find("read_something")).thenReturn(Optional.of(readTool));
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class))).thenReturn(Optional.of(response));

        mcpManager.handle(batch);

        InOrder inOrder = inOrder(mcpToolScopeValidator, mcpProtocolManager);
        inOrder.verify(mcpToolScopeValidator).validateScopes("read_something", Set.of(OauthScope.TASKS_READ), token);
        inOrder.verify(mcpProtocolManager).handle(any(McpJsonRpcRequest.class), any(McpToolContext.class));
    }

    @Test
    void should_refuse_the_whole_batch_when_one_call_lacks_a_scope() {
        McpJsonRpcRequest ping = request(1, "ping");
        McpJsonRpcRequest call = request(2, "tools/call");
        McpJsonRpcRequestBatch batch = new McpJsonRpcRequestBatch(List.of(ping, call), true);
        OauthAccessTokenVo token = token();
        McpTool writeTool = McpTestTools.writeTool();
        McpAuthChallengeException challenge = new McpAuthChallengeException("insufficient_scope", "This tool needs a permission that was not granted.", "Bearer", true);
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token));
        when(mcpProtocolManager.isToolCall(ping)).thenReturn(false);
        when(mcpProtocolManager.isToolCall(call)).thenReturn(true);
        when(mcpProtocolManager.toolNameOf(call)).thenReturn("write_something");
        when(mcpToolRegistry.find("write_something")).thenReturn(Optional.of(writeTool));
        doThrow(challenge).when(mcpToolScopeValidator).validateScopes("write_something", Set.of(OauthScope.TASKS_WRITE), token);

        assertThatThrownBy(() -> mcpManager.handle(batch)).isSameAs(challenge);

        verify(mcpProtocolManager, never()).handle(any(McpJsonRpcRequest.class), any(McpToolContext.class));
    }

    @Test
    void should_leave_an_unknown_tool_to_the_protocol_error() {
        McpJsonRpcRequest call = request(1, "tools/call");
        McpJsonRpcRequestBatch batch = single(call);
        McpJsonRpcResponse response = McpJsonRpcResponse.success(call.getId(), new McpEmptyResult());
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token()));
        when(mcpProtocolManager.isToolCall(call)).thenReturn(true);
        when(mcpProtocolManager.toolNameOf(call)).thenReturn("no_such_tool");
        when(mcpToolRegistry.find("no_such_tool")).thenReturn(Optional.empty());
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class))).thenReturn(Optional.of(response));

        McpExchange exchange = mcpManager.handle(batch);

        assertThat(exchange.getBody()).isSameAs(response);
        verify(mcpToolScopeValidator, never()).validateScopes(anyString(), any(), any());
    }

    @Test
    void should_leave_a_call_without_tool_name_to_the_protocol_error() {
        McpJsonRpcRequest call = request(1, "tools/call");
        McpJsonRpcRequestBatch batch = single(call);
        McpJsonRpcResponse response = McpJsonRpcResponse.success(call.getId(), new McpEmptyResult());
        when(oauthAccessTokenResolver.currentAccessToken()).thenReturn(Optional.of(token()));
        when(mcpProtocolManager.isToolCall(call)).thenReturn(true);
        when(mcpProtocolManager.toolNameOf(call)).thenReturn(null);
        when(mcpProtocolManager.handle(any(McpJsonRpcRequest.class), any(McpToolContext.class))).thenReturn(Optional.of(response));

        McpExchange exchange = mcpManager.handle(batch);

        assertThat(exchange.getBody()).isSameAs(response);
        verifyNoInteractions(mcpToolRegistry);
    }

    private McpJsonRpcRequestBatch single(McpJsonRpcRequest request) {
        return new McpJsonRpcRequestBatch(List.of(request), false);
    }

    private McpJsonRpcRequest request(Integer id, String method) {
        McpJsonRpcRequest request = new McpJsonRpcRequest();
        request.setJsonrpc("2.0");
        request.setMethod(method);
        if (Objects.nonNull(id)) {
            request.setId(IntNode.valueOf(id));
        }
        return request;
    }

    private OauthAccessTokenVo token() {
        OauthAccessTokenVo token = new OauthAccessTokenVo();
        token.setAccountId(McpToolFixtures.ACCOUNT_ID);
        token.setConnectionId("connection-1");
        token.setClientId("https://claude.ai/client.json");
        token.setScopes(GRANTED_SCOPES);
        return token;
    }
}
