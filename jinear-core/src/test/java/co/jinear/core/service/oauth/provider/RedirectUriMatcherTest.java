package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RedirectUriMatcherTest extends BaseTest {

    private final RedirectUriMatcher redirectUriMatcher = new RedirectUriMatcher();

    @Test
    void should_match_an_exact_https_redirect() {
        boolean matches = redirectUriMatcher.matches("https://claude.ai/api/mcp/auth_callback", "https://claude.ai/api/mcp/auth_callback");

        assertThat(matches).isTrue();
    }

    @Test
    void should_not_match_a_different_https_path() {
        boolean matches = redirectUriMatcher.matches("https://claude.ai/api/mcp/auth_callback", "https://claude.ai/api/mcp/other");

        assertThat(matches).isFalse();
    }

    @Test
    void should_not_match_a_different_https_host() {
        boolean matches = redirectUriMatcher.matches("https://claude.ai/api/mcp/auth_callback", "https://evil.example/api/mcp/auth_callback");

        assertThat(matches).isFalse();
    }

    @Test
    void should_ignore_the_port_on_loopback_ip_literals() {
        boolean matches = redirectUriMatcher.matches("http://127.0.0.1/callback", "http://127.0.0.1:51763/callback");

        assertThat(matches).isTrue();
    }

    @Test
    void should_ignore_the_port_on_localhost() {
        boolean matches = redirectUriMatcher.matches("http://localhost/callback", "http://localhost:3118/callback");

        assertThat(matches).isTrue();
    }

    @Test
    void should_not_treat_localhost_and_the_ip_literal_as_the_same_host() {
        boolean matches = redirectUriMatcher.matches("http://localhost/callback", "http://127.0.0.1:3118/callback");

        assertThat(matches).isFalse();
    }

    @Test
    void should_still_compare_the_loopback_path() {
        boolean matches = redirectUriMatcher.matches("http://localhost/callback", "http://localhost:3118/steal");

        assertThat(matches).isFalse();
    }

    @Test
    void should_not_ignore_the_loopback_scheme() {
        boolean matches = redirectUriMatcher.matches("http://localhost/callback", "https://localhost:3118/callback");

        assertThat(matches).isFalse();
    }

    @Test
    void should_treat_an_empty_loopback_path_as_the_root() {
        boolean matches = redirectUriMatcher.matches("http://127.0.0.1", "http://127.0.0.1:8080/");

        assertThat(matches).isTrue();
    }

    @Test
    void should_not_ignore_the_port_on_a_public_host() {
        boolean matches = redirectUriMatcher.matches("https://example.com/cb", "https://example.com:8443/cb");

        assertThat(matches).isFalse();
    }

    @Test
    void should_not_match_when_a_uri_cannot_be_parsed() {
        boolean matches = redirectUriMatcher.matches("http://localhost/callback", "http://local host/callback");

        assertThat(matches).isFalse();
    }

    @Test
    void should_not_match_a_loopback_redirect_against_a_public_one() {
        boolean matches = redirectUriMatcher.matches("https://claude.ai/cb", "http://localhost:80/cb");

        assertThat(matches).isFalse();
    }

    @Test
    void should_match_any_of_the_registered_redirects() {
        List<String> registered = List.of("https://claude.ai/api/mcp/auth_callback", "http://localhost/callback");

        boolean loopbackMatches = redirectUriMatcher.matchesAny(registered, "http://localhost:9999/callback");
        boolean foreignMatches = redirectUriMatcher.matchesAny(registered, "https://evil.example/cb");

        assertThat(loopbackMatches).isTrue();
        assertThat(foreignMatches).isFalse();
    }

    @Test
    void should_not_match_a_missing_or_blank_requested_redirect() {
        List<String> registered = List.of("https://claude.ai/cb");

        assertThat(redirectUriMatcher.matchesAny(registered, null)).isFalse();
        assertThat(redirectUriMatcher.matchesAny(registered, "  ")).isFalse();
    }

    @Test
    void should_detect_a_loopback_uri() {
        assertThat(redirectUriMatcher.isLoopback("http://127.0.0.1:1234/cb")).isTrue();
        assertThat(redirectUriMatcher.isLoopback("http://[::1]:1234/cb")).isTrue();
        assertThat(redirectUriMatcher.isLoopback("https://claude.ai/cb")).isFalse();
        assertThat(redirectUriMatcher.isLoopback("not a uri")).isFalse();
        assertThat(redirectUriMatcher.isLoopback(null)).isFalse();
    }

    @Test
    void should_flag_a_client_that_only_ever_redirects_to_loopback() {
        boolean loopbackOnly = redirectUriMatcher.allLoopback(List.of("http://localhost/callback", "http://127.0.0.1/callback"));
        boolean mixed = redirectUriMatcher.allLoopback(List.of("http://localhost/callback", "https://claude.ai/cb"));
        boolean empty = redirectUriMatcher.allLoopback(List.of());

        assertThat(loopbackOnly).isTrue();
        assertThat(mixed).isFalse();
        assertThat(empty).isFalse();
    }
}
