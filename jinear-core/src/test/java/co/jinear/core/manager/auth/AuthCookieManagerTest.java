package co.jinear.core.manager.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthCookieManagerTest extends BaseTest {

    private static final String JWT_TOKEN = "jwt-token-1";
    private static final String DOMAIN = "jinear.test";
    private static final long JWT_COOKIE_MAX_AGE_SECONDS = 180L * 24 * 60 * 60;
    private static final String STATE_TOKEN = "state-token-1";
    private static final long STATE_COOKIE_MAX_AGE_SECONDS = 10L * 60;

    @Mock
    private JwtHelper jwtHelper;

    private AuthCookieManager authCookieManager;

    @BeforeEach
    void setUp() {
        authCookieManager = new AuthCookieManager(
                jwtHelper
        );
    }

    @Test
    void should_add_http_only_jwt_cookie_with_one_hundred_eighty_days_max_age() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtHelper.isSecure()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getIncludeDomain()).thenReturn(Boolean.FALSE);
        when(jwtHelper.getIncludeSameSite()).thenReturn(Boolean.FALSE);

        authCookieManager.addAuthCookie(JWT_TOKEN, response);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).startsWith(JwtHelper.JWT_COOKIE + "=" + JWT_TOKEN);
        assertThat(setCookie).contains("Path=/");
        assertThat(setCookie).contains("Max-Age=" + JWT_COOKIE_MAX_AGE_SECONDS);
        assertThat(setCookie).contains("Secure");
        assertThat(setCookie).contains("HttpOnly");
        assertThat(setCookie).doesNotContain("Domain=");
        assertThat(setCookie).doesNotContain("SameSite=");
        verify(jwtHelper, never()).getDomain();
        verify(jwtHelper, never()).getSameSite();
    }

    @Test
    void should_add_domain_and_same_site_when_they_are_enabled() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtHelper.isSecure()).thenReturn(Boolean.FALSE);
        when(jwtHelper.getIncludeDomain()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getDomain()).thenReturn(DOMAIN);
        when(jwtHelper.getIncludeSameSite()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getSameSite()).thenReturn("Lax");

        authCookieManager.addAuthCookie(JWT_TOKEN, response);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("Domain=" + DOMAIN);
        assertThat(setCookie).contains("SameSite=Lax");
        assertThat(setCookie).doesNotContain("Secure");
    }

    @Test
    void should_invalidate_jwt_cookie_with_empty_value_and_zero_max_age() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtHelper.isSecure()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getIncludeDomain()).thenReturn(Boolean.FALSE);
        when(jwtHelper.getIncludeSameSite()).thenReturn(Boolean.FALSE);

        authCookieManager.invalidateAuthCookie(response);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).startsWith(JwtHelper.JWT_COOKIE + "=;");
        assertThat(setCookie).contains("Max-Age=0");
        assertThat(setCookie).contains("HttpOnly");
        assertThat(setCookie).contains("Path=/");
    }

    @Test
    void should_add_http_only_google_oauth_state_cookie_with_ten_minutes_max_age() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtHelper.isSecure()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getIncludeDomain()).thenReturn(Boolean.FALSE);
        when(jwtHelper.getIncludeSameSite()).thenReturn(Boolean.FALSE);

        authCookieManager.addGoogleOAuthStateCookie(STATE_TOKEN, response);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).startsWith(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE + "=" + STATE_TOKEN);
        assertThat(setCookie).contains("Path=/");
        assertThat(setCookie).contains("Max-Age=" + STATE_COOKIE_MAX_AGE_SECONDS);
        assertThat(setCookie).contains("Secure");
        assertThat(setCookie).contains("HttpOnly");
    }

    @Test
    void should_add_the_domain_and_same_site_of_the_auth_cookie_to_the_google_oauth_state_cookie() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtHelper.isSecure()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getIncludeDomain()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getDomain()).thenReturn(DOMAIN);
        when(jwtHelper.getIncludeSameSite()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getSameSite()).thenReturn("None");

        authCookieManager.addGoogleOAuthStateCookie(STATE_TOKEN, response);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("Domain=" + DOMAIN);
        assertThat(setCookie).contains("SameSite=None");
    }

    @Test
    void should_invalidate_google_oauth_state_cookie_with_empty_value_and_zero_max_age() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(jwtHelper.isSecure()).thenReturn(Boolean.TRUE);
        when(jwtHelper.getIncludeDomain()).thenReturn(Boolean.FALSE);
        when(jwtHelper.getIncludeSameSite()).thenReturn(Boolean.FALSE);

        authCookieManager.invalidateGoogleOAuthStateCookie(response);

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).startsWith(AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE + "=;");
        assertThat(setCookie).contains("Max-Age=0");
        assertThat(setCookie).contains("Path=/");
    }
}
