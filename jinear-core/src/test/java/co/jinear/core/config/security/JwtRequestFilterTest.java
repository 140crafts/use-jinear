package co.jinear.core.config.security;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.vo.auth.SessionStateVo;
import co.jinear.core.service.robot.RobotTokenValidator;
import co.jinear.core.service.session.SessionStateService;
import co.jinear.core.system.JwtHelper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.SignatureException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtRequestFilterTest extends BaseTest {

    private static final String COOKIE_TOKEN = "cookie-token";
    private static final String BEARER_TOKEN = "bearer-token";
    private static final String ROBOT_TOKEN = "robot-token";
    private static final String ACCOUNT_ID = "account-1";
    private static final String ROBOT_ID = "robot-1";
    private static final String API_PATH = "/v1/account";
    private static final String SESSION_INFO_ID = "session-1";
    private static final List<SimpleGrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    @Mock
    private JwtHelper jwtHelper;
    @Mock
    private RobotTokenValidator robotTokenValidator;
    @Mock
    private SessionStateService sessionStateService;

    private JwtRequestFilter jwtRequestFilter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain filterChain;

    @BeforeEach
    void setUp() {
        jwtRequestFilter = new JwtRequestFilter(
                jwtHelper,
                robotTokenValidator,
                sessionStateService
        );
        request = new MockHttpServletRequest();
        request.setServletPath(API_PATH);
        response = new MockHttpServletResponse();
        filterChain = new MockFilterChain();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_continue_without_authentication_when_request_has_no_token() throws Exception {
        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isSameAs(request);
        verifyNoInteractions(jwtHelper, robotTokenValidator);
    }

    @Test
    void should_authenticate_subject_of_jwt_cookie() throws Exception {
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        givenValidToken(COOKIE_TOKEN, ACCOUNT_ID);

        jwtRequestFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getPrincipal()).isEqualTo(ACCOUNT_ID);
        assertThat(authentication.getCredentials()).isEqualTo(COOKIE_TOKEN);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void should_ignore_cookies_with_other_names() throws Exception {
        request.setCookies(new Cookie("OTHER", COOKIE_TOKEN));

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtHelper);
    }

    @Test
    void should_authenticate_subject_of_bearer_token() throws Exception {
        request.addHeader("Authorization", "Bearer " + BEARER_TOKEN);
        givenValidToken(BEARER_TOKEN, ACCOUNT_ID);

        jwtRequestFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getPrincipal()).isEqualTo(ACCOUNT_ID);
        assertThat(authentication.getCredentials()).isEqualTo(BEARER_TOKEN);
    }

    @Test
    void should_ignore_authorization_header_without_bearer_prefix() throws Exception {
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtHelper);
    }

    @Test
    void should_ignore_token_with_invalid_signature_and_continue() throws Exception {
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        when(jwtHelper.validateToken(COOKIE_TOKEN)).thenThrow(new SignatureException("bad signature"));

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void should_validate_robot_token_before_authentication() throws Exception {
        request.addHeader("Authorization", "Bearer " + ROBOT_TOKEN);
        when(jwtHelper.validateToken(ROBOT_TOKEN)).thenReturn(true);
        when(jwtHelper.isRobot(ROBOT_TOKEN)).thenReturn(true);
        when(jwtHelper.getSubjectFromToken(ROBOT_TOKEN)).thenReturn(ROBOT_ID);
        when(jwtHelper.getGrantedAuthorities(ROBOT_TOKEN)).thenReturn(List.of(new SimpleGrantedAuthority("ROLE_ROBOT")));

        jwtRequestFilter.doFilter(request, response, filterChain);

        verify(robotTokenValidator).validate(ROBOT_TOKEN);
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(ROBOT_ID);
    }

    @Test
    void should_not_authenticate_robot_token_that_fails_validation() {
        request.addHeader("Authorization", "Bearer " + ROBOT_TOKEN);
        when(jwtHelper.validateToken(ROBOT_TOKEN)).thenReturn(true);
        when(jwtHelper.isRobot(ROBOT_TOKEN)).thenReturn(true);
        doThrow(new NoAccessException()).when(robotTokenValidator).validate(ROBOT_TOKEN);

        assertThatThrownBy(() -> jwtRequestFilter.doFilter(request, response, filterChain))
                .isInstanceOf(NoAccessException.class);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void should_keep_existing_authentication_without_reading_tokens() throws Exception {
        UsernamePasswordAuthenticationToken existing = new UsernamePasswordAuthenticationToken(ACCOUNT_ID, null, AUTHORITIES);
        SecurityContextHolder.getContext().setAuthentication(existing);
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(existing);
        verifyNoInteractions(jwtHelper);
    }

    @Test
    void should_skip_mcp_endpoint_and_well_known_paths() throws Exception {
        request.setServletPath("/mcp");
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        MockHttpServletRequest wellKnownRequest = new MockHttpServletRequest();
        wellKnownRequest.setServletPath("/.well-known/oauth-protected-resource");
        wellKnownRequest.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));

        jwtRequestFilter.doFilter(request, response, filterChain);
        jwtRequestFilter.doFilter(wellKnownRequest, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isSameAs(request);
        verifyNoInteractions(jwtHelper);
    }

    @Test
    void should_take_authorities_from_the_session_state_and_not_from_the_token() throws Exception {
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        givenValidToken(COOKIE_TOKEN, ACCOUNT_ID);

        jwtRequestFilter.doFilter(request, response, filterChain);

        verify(jwtHelper, never()).getGrantedAuthorities(COOKIE_TOKEN);
    }

    @Test
    void should_ignore_token_whose_session_is_not_active() throws Exception {
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        when(jwtHelper.getSubjectFromToken(COOKIE_TOKEN)).thenReturn(ACCOUNT_ID);
        when(jwtHelper.getSessionIdFromToken(COOKIE_TOKEN)).thenReturn(SESSION_INFO_ID);
        when(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).thenReturn(Optional.empty());

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void should_ignore_expired_token_and_continue() throws Exception {
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        when(jwtHelper.validateToken(COOKIE_TOKEN)).thenThrow(new ExpiredJwtException(null, null, "expired"));

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isSameAs(request);
    }

    @Test
    void should_keep_only_service_authorities_of_a_token_without_a_session() throws Exception {
        request.addHeader("Authorization", "Bearer " + BEARER_TOKEN);
        when(jwtHelper.getSubjectFromToken(BEARER_TOKEN)).thenReturn("payment-processor");
        when(jwtHelper.getGrantedAuthorities(BEARER_TOKEN)).thenReturn(List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"), new SimpleGrantedAuthority("ROLE_ADMIN")));

        jwtRequestFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_INTERNAL");
        verifyNoInteractions(sessionStateService);
    }

    @Test
    void should_ignore_account_token_without_a_session() throws Exception {
        request.setCookies(new Cookie(JwtHelper.JWT_COOKIE, COOKIE_TOKEN));
        when(jwtHelper.getSubjectFromToken(COOKIE_TOKEN)).thenReturn(ACCOUNT_ID);
        when(jwtHelper.getGrantedAuthorities(COOKIE_TOKEN)).thenReturn(AUTHORITIES);

        jwtRequestFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private void givenValidToken(String token, String subject) {
        SessionStateVo sessionStateVo = new SessionStateVo();
        sessionStateVo.setAuthorities(List.of("ROLE_USER"));
        when(jwtHelper.validateToken(token)).thenReturn(true);
        when(jwtHelper.isRobot(token)).thenReturn(false);
        when(jwtHelper.getSubjectFromToken(token)).thenReturn(subject);
        when(jwtHelper.getSessionIdFromToken(token)).thenReturn(SESSION_INFO_ID);
        when(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, subject)).thenReturn(Optional.of(sessionStateVo));
    }
}
