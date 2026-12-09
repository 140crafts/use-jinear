package co.jinear.core.system.oauth;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OauthRedirectUriBuilderTest extends BaseTest {

    @Test
    void should_append_the_parameters_with_a_question_mark() {
        String redirect = OauthRedirectUriBuilder.buildRedirect("https://claude.ai/cb", Map.of("code", "abc"), null);

        assertThat(redirect).isEqualTo("https://claude.ai/cb?code=abc");
    }

    @Test
    void should_append_with_an_ampersand_when_the_redirect_has_a_query() {
        String redirect = OauthRedirectUriBuilder.buildRedirect("https://claude.ai/cb?tenant=1", Map.of("code", "abc"), null);

        assertThat(redirect).isEqualTo("https://claude.ai/cb?tenant=1&code=abc");
    }

    @Test
    void should_add_the_state_last() {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put("code", "abc");
        parameters.put("extra", "x");

        String redirect = OauthRedirectUriBuilder.buildRedirect("https://claude.ai/cb", parameters, "state-1");

        assertThat(redirect).isEqualTo("https://claude.ai/cb?code=abc&extra=x&state=state-1");
    }

    @Test
    void should_omit_a_null_or_blank_state() {
        String withNull = OauthRedirectUriBuilder.buildRedirect("https://claude.ai/cb", Map.of("code", "abc"), null);
        String withBlank = OauthRedirectUriBuilder.buildRedirect("https://claude.ai/cb", Map.of("code", "abc"), "  ");

        assertThat(withNull).doesNotContain("state");
        assertThat(withBlank).doesNotContain("state");
    }

    @Test
    void should_encode_names_and_values() {
        String redirect = OauthRedirectUriBuilder.buildRedirect("https://claude.ai/cb", Map.of("error_description", "a b&c=d"), "s t");

        assertThat(redirect).isEqualTo("https://claude.ai/cb?error_description=a+b%26c%3Dd&state=s+t");
    }
}
