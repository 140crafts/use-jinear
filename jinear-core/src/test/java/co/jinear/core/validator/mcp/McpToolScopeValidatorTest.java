package co.jinear.core.validator.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.mcp.McpAuthChallengeException;
import co.jinear.core.model.enumtype.mcp.McpToolCallStatus;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.mcp.McpDiscoveryService;
import co.jinear.core.service.mcp.McpToolCallLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpToolScopeValidatorTest extends BaseTest {

    private static final String RESOURCE_METADATA = "https://api.jinear.test/.well-known/oauth-protected-resource/mcp";
    private static final String EVERY_SCOPE = Arrays.stream(OauthScope.values())
            .map(OauthScope::getValue)
            .collect(Collectors.joining(" "));

    @Mock
    private McpToolCallLogService mcpToolCallLogService;

    @Mock
    private McpDiscoveryService mcpDiscoveryService;

    private McpToolScopeValidator mcpToolScopeValidator;

    @BeforeEach
    void setUp() {
        mcpToolScopeValidator = new McpToolScopeValidator(mcpToolCallLogService, mcpDiscoveryService);
    }

    @Test
    void should_pass_when_a_token_is_present() {
        OauthAccessTokenVo token = token(Set.of());
        Optional<OauthAccessTokenVo> currentToken = Optional.of(token);

        mcpToolScopeValidator.validateAuthenticated(currentToken);

        verifyNoInteractions(mcpDiscoveryService, mcpToolCallLogService);
    }

    @Test
    void should_challenge_with_every_scope_when_no_token_is_present() {
        when(mcpDiscoveryService.protectedResourceMetadataUrl()).thenReturn(RESOURCE_METADATA);
        Optional<OauthAccessTokenVo> noToken = Optional.empty();

        assertThatThrownBy(() -> mcpToolScopeValidator.validateAuthenticated(noToken))
                .isInstanceOfSatisfying(McpAuthChallengeException.class, exception -> {
                    assertThat(exception.isForbidden()).isFalse();
                    assertThat(exception.getErrorCode()).isEqualTo("invalid_token");
                    assertThat(exception.getMessage()).isEqualTo("Authentication is required.");
                    assertThat(exception.getChallenge()).isEqualTo("Bearer error=\"invalid_token\", "
                            + "error_description=\"Authentication is required.\", "
                            + "resource_metadata=\"" + RESOURCE_METADATA + "\", "
                            + "scope=\"" + EVERY_SCOPE + "\"");
                });

        verifyNoInteractions(mcpToolCallLogService);
    }

    @Test
    void should_pass_when_the_token_grants_every_required_scope() {
        OauthAccessTokenVo token = token(Set.of("tasks:read", "tasks:write", "notes:read"));
        Set<OauthScope> requiredScopes = Set.of(OauthScope.TASKS_READ, OauthScope.TASKS_WRITE);

        mcpToolScopeValidator.validateScopes("update_task", requiredScopes, token);

        verifyNoInteractions(mcpToolCallLogService, mcpDiscoveryService);
    }

    @Test
    void should_pass_a_tool_that_requires_no_scope() {
        OauthAccessTokenVo token = token(Set.of());
        Set<OauthScope> requiredScopes = Set.of();

        mcpToolScopeValidator.validateScopes("public_ping", requiredScopes, token);

        verifyNoInteractions(mcpToolCallLogService, mcpDiscoveryService);
    }

    @Test
    void should_record_the_rejection_and_ask_to_step_up_while_keeping_the_granted_scopes() {
        when(mcpDiscoveryService.protectedResourceMetadataUrl()).thenReturn(RESOURCE_METADATA);
        OauthAccessTokenVo token = token(Set.of("tasks:read"));
        Set<OauthScope> requiredScopes = Set.of(OauthScope.TASKS_WRITE);

        assertThatThrownBy(() -> mcpToolScopeValidator.validateScopes("update_task", requiredScopes, token))
                .isInstanceOfSatisfying(McpAuthChallengeException.class, exception -> {
                    assertThat(exception.isForbidden()).isTrue();
                    assertThat(exception.getErrorCode()).isEqualTo("insufficient_scope");
                    assertThat(exception.getChallenge()).isEqualTo("Bearer error=\"insufficient_scope\", "
                            + "scope=\"tasks:read tasks:write\", "
                            + "resource_metadata=\"" + RESOURCE_METADATA + "\", "
                            + "error_description=\"This tool needs a permission that was not granted.\"");
                });

        verify(mcpToolCallLogService).recordRejection("account-1", "connection-1", "https://claude.ai/client.json",
                "update_task", McpToolCallStatus.FORBIDDEN);
    }

    private OauthAccessTokenVo token(Set<String> scopes) {
        OauthAccessTokenVo token = new OauthAccessTokenVo();
        token.setAccountId("account-1");
        token.setConnectionId("connection-1");
        token.setClientId("https://claude.ai/client.json");
        token.setScopes(scopes);
        return token;
    }
}
