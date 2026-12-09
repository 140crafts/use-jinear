package co.jinear.core.validator.oauth;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.vo.oauth.OauthAuthorizeRequestVo;
import co.jinear.core.model.vo.oauth.OauthClientMetadataVo;
import co.jinear.core.model.vo.oauth.OauthErrorVo;
import co.jinear.core.service.oauth.provider.OauthClientService;
import co.jinear.core.service.oauth.provider.PkceValidator;
import co.jinear.core.service.oauth.provider.RedirectUriMatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthAuthorizeRequestValidatorTest extends BaseTest {

    private static final String CLIENT_ID = "https://claude.test/client";
    private static final String REDIRECT_URI = "https://claude.test/callback";
    private static final String RESOURCE = "https://api.jinear.test/mcp";

    @Mock
    private OauthClientService oauthClientService;
    @Mock
    private RedirectUriMatcher redirectUriMatcher;

    private OauthAuthorizeRequestValidator oauthAuthorizeRequestValidator;

    @BeforeEach
    void setUp() {
        McpProperties mcpProperties = new McpProperties();
        mcpProperties.setResourceUrl(RESOURCE);
        oauthAuthorizeRequestValidator = new OauthAuthorizeRequestValidator(
                oauthClientService,
                redirectUriMatcher,
                new PkceValidator(),
                mcpProperties
        );
    }

    @Test
    void should_throw_rather_than_redirect_when_the_redirect_uri_is_not_registered() {
        stubRegisteredRedirects();
        when(redirectUriMatcher.matchesAny(List.of(REDIRECT_URI), REDIRECT_URI)).thenReturn(false);

        assertThatThrownBy(() -> oauthAuthorizeRequestValidator.validateClientAndRedirectUri(usable().build()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.invalid-redirect-uri");
    }

    @Test
    void should_accept_a_registered_redirect_uri() {
        stubRegisteredRedirects();
        when(redirectUriMatcher.matchesAny(List.of(REDIRECT_URI), REDIRECT_URI)).thenReturn(true);

        oauthAuthorizeRequestValidator.validateClientAndRedirectUri(usable().build());

        verify(oauthClientService).resolveForAuthorization(CLIENT_ID);
    }

    @Test
    void should_refuse_anything_but_the_authorization_code_flow() {
        Optional<OauthErrorVo> error = oauthAuthorizeRequestValidator.validateRequestParameters(usable().responseType("token").build());

        assertThat(error).isPresent();
        assertThat(error.get().getError()).isEqualTo("unsupported_response_type");
    }

    @Test
    void should_refuse_a_missing_response_type() {
        Optional<OauthErrorVo> error = oauthAuthorizeRequestValidator.validateRequestParameters(usable().responseType(null).build());

        assertThat(error).isPresent();
        assertThat(error.get().getError()).isEqualTo("unsupported_response_type");
    }

    @Test
    void should_require_a_pkce_challenge() {
        Optional<OauthErrorVo> missing = oauthAuthorizeRequestValidator.validateRequestParameters(usable().codeChallenge(null).build());
        Optional<OauthErrorVo> blank = oauthAuthorizeRequestValidator.validateRequestParameters(usable().codeChallenge("  ").build());

        assertThat(missing).get().extracting(OauthErrorVo::getError).isEqualTo("invalid_request");
        assertThat(blank).get().extracting(OauthErrorVo::getError).isEqualTo("invalid_request");
    }

    @Test
    void should_refuse_the_plain_challenge_method() {
        Optional<OauthErrorVo> error = oauthAuthorizeRequestValidator.validateRequestParameters(usable().codeChallengeMethod("plain").build());

        assertThat(error).isPresent();
        assertThat(error.get().getError()).isEqualTo("invalid_request");
    }

    @Test
    void should_refuse_a_missing_challenge_method() {
        Optional<OauthErrorVo> error = oauthAuthorizeRequestValidator.validateRequestParameters(usable().codeChallengeMethod(null).build());

        assertThat(error).isPresent();
        assertThat(error.get().getError()).isEqualTo("invalid_request");
    }

    @Test
    void should_refuse_a_token_requested_for_another_resource() {
        Optional<OauthErrorVo> error = oauthAuthorizeRequestValidator.validateRequestParameters(
                usable().resource("https://someone-else.test/mcp").build());

        assertThat(error).isPresent();
        assertThat(error.get().getError()).isEqualTo("invalid_target");
    }

    @Test
    void should_accept_an_absent_resource_and_ignore_trailing_slash_and_case() {
        assertThat(oauthAuthorizeRequestValidator.validateRequestParameters(usable().resource(null).build())).isEmpty();
        assertThat(oauthAuthorizeRequestValidator.validateRequestParameters(usable().resource("").build())).isEmpty();
        assertThat(oauthAuthorizeRequestValidator.validateRequestParameters(usable().resource("https://API.jinear.test/mcp/").build())).isEmpty();
    }

    @Test
    void should_pass_a_usable_request() {
        Optional<OauthErrorVo> error = oauthAuthorizeRequestValidator.validateRequestParameters(usable().build());

        assertThat(error).isEmpty();
    }

    private void stubRegisteredRedirects() {
        OauthClientMetadataVo client = new OauthClientMetadataVo();
        when(oauthClientService.resolveForAuthorization(CLIENT_ID)).thenReturn(client);
        when(oauthClientService.redirectUrisOf(client)).thenReturn(List.of(REDIRECT_URI));
    }

    private OauthAuthorizeRequestVo.OauthAuthorizeRequestVoBuilder usable() {
        return OauthAuthorizeRequestVo.builder()
                .responseType("code")
                .clientId(CLIENT_ID)
                .redirectUri(REDIRECT_URI)
                .codeChallenge("a-challenge")
                .codeChallengeMethod("S256")
                .resource(RESOURCE);
    }
}
