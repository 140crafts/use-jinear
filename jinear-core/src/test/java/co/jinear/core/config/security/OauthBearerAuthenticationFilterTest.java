package co.jinear.core.config.security;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import co.jinear.core.service.oauth.provider.OauthAccessTokenResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthBearerAuthenticationFilterTest extends BaseTest {

    private static final String MCP_PATH = "/mcp";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private OauthAccessTokenResolver oauthAccessTokenResolver;
    @Mock
    private FilterChain filterChain;

    private OauthBearerAuthenticationFilter oauthBearerAuthenticationFilter;

    @BeforeEach
    void setUp() {
        oauthBearerAuthenticationFilter = new OauthBearerAuthenticationFilter(oauthAccessTokenResolver);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_authenticate_the_account_of_a_valid_bearer_token() throws ServletException, IOException {
        MockHttpServletRequest request = buildRequest(MCP_PATH, "Bearer abc");
        MockHttpServletResponse response = new MockHttpServletResponse();
        OauthAccessTokenVo accessToken = new OauthAccessTokenVo();
        accessToken.setAccountId(ACCOUNT_ID);
        accessToken.setScopes(Set.of("tasks:read"));
        when(oauthAccessTokenResolver.extractBearer("Bearer abc")).thenReturn(Optional.of("abc"));
        when(oauthAccessTokenResolver.resolve("abc")).thenReturn(Optional.of(accessToken));

        oauthBearerAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getPrincipal()).isEqualTo(ACCOUNT_ID);
        assertThat(authentication.getDetails()).isSameAs(accessToken);
        assertThat(authentication.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void should_give_only_the_agent_role_to_an_agent_token_on_the_agent_runner_path() throws ServletException, IOException {
        MockHttpServletRequest request = buildRequest("/v1/agent-runner/login", "Bearer jna_abc");
        OauthAccessTokenVo accessToken = new OauthAccessTokenVo();
        accessToken.setAccountId(ACCOUNT_ID);
        accessToken.setRoleType(RoleType.AGENT);
        when(oauthAccessTokenResolver.extractBearer("Bearer jna_abc")).thenReturn(Optional.of("jna_abc"));
        when(oauthAccessTokenResolver.resolve("jna_abc")).thenReturn(Optional.of(accessToken));

        oauthBearerAuthenticationFilter.doFilter(request, new MockHttpServletResponse(), filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_AGENT");
    }

    @Test
    void should_leave_the_request_anonymous_when_the_token_does_not_resolve() throws ServletException, IOException {
        MockHttpServletRequest request = buildRequest(MCP_PATH, "Bearer abc");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(oauthAccessTokenResolver.extractBearer("Bearer abc")).thenReturn(Optional.of("abc"));
        when(oauthAccessTokenResolver.resolve("abc")).thenReturn(Optional.empty());

        oauthBearerAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void should_leave_the_request_anonymous_without_a_bearer_header() throws ServletException, IOException {
        MockHttpServletRequest request = buildRequest(MCP_PATH, null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(oauthAccessTokenResolver.extractBearer(null)).thenReturn(Optional.empty());

        oauthBearerAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void should_not_replace_an_authentication_that_is_already_present() throws ServletException, IOException {
        MockHttpServletRequest request = buildRequest(MCP_PATH, "Bearer abc");
        MockHttpServletResponse response = new MockHttpServletResponse();
        UsernamePasswordAuthenticationToken existing = new UsernamePasswordAuthenticationToken("session-account", null);
        SecurityContextHolder.getContext().setAuthentication(existing);

        oauthBearerAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(existing);
        verifyNoInteractions(oauthAccessTokenResolver);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void should_skip_paths_that_are_neither_mcp_nor_agent_runner() throws ServletException, IOException {
        MockHttpServletRequest request = buildRequest("/v1/task/1", "Bearer abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        oauthBearerAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(oauthAccessTokenResolver);
        verify(filterChain).doFilter(request, response);
    }

    private MockHttpServletRequest buildRequest(String servletPath, String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", servletPath);
        request.setServletPath(servletPath);
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return request;
    }
}
