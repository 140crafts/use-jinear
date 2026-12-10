package co.jinear.core.validator.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthAuthorizationCodeDto;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.request.oauth.OauthTokenRequest;
import co.jinear.core.service.oauth.provider.PkceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthTokenRequestValidatorTest extends BaseTest {

    private static final String CLIENT_ID = "client-1";
    private static final String REDIRECT_URI = "https://claude.ai/cb";
    private static final String VERIFIER = "v".repeat(64);
    private static final String CHALLENGE = "challenge";
    private static final String RESOURCE = "https://api.jinear.test/mcp";
    private static final String INVALID_GRANT = "oauth.error.invalid-grant";

    @Mock
    private PkceValidator pkceValidator;
    @Mock
    private OauthResourceIndicatorValidator oauthResourceIndicatorValidator;

    private OauthTokenRequestValidator oauthTokenRequestValidator;

    @BeforeEach
    void setUp() {
        oauthTokenRequestValidator = new OauthTokenRequestValidator(
                pkceValidator,
                oauthResourceIndicatorValidator
        );
    }

    @Test
    void should_pass_a_request_that_matches_the_code() {
        when(pkceValidator.verify(VERIFIER, CHALLENGE)).thenReturn(true);

        oauthTokenRequestValidator.validateAuthorizationCodeGrant(buildRequest(), buildCode());

        verify(oauthResourceIndicatorValidator).validateResourceMatches(RESOURCE, INVALID_GRANT);
    }

    @Test
    void should_pass_a_request_without_a_client_id_when_pkce_matches() {
        OauthTokenRequest request = buildRequest();
        request.setClientId(null);
        when(pkceValidator.verify(VERIFIER, CHALLENGE)).thenReturn(true);

        oauthTokenRequestValidator.validateAuthorizationCodeGrant(request, buildCode());
    }

    @Test
    void should_throw_when_the_code_belongs_to_another_client() {
        OauthTokenRequest request = buildRequest();
        request.setClientId("client-2");

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateAuthorizationCodeGrant(request, buildCode()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(pkceValidator);
        verifyNoInteractions(oauthResourceIndicatorValidator);
    }

    @Test
    void should_throw_when_the_redirect_uri_differs() {
        OauthTokenRequest request = buildRequest();
        request.setRedirectUri("https://claude.ai/other");

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateAuthorizationCodeGrant(request, buildCode()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(pkceValidator);
    }

    @Test
    void should_throw_when_the_redirect_uri_is_missing() {
        OauthTokenRequest request = buildRequest();
        request.setRedirectUri(null);

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateAuthorizationCodeGrant(request, buildCode()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_throw_when_the_code_verifier_does_not_match() {
        when(pkceValidator.verify(VERIFIER, CHALLENGE)).thenReturn(false);

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateAuthorizationCodeGrant(buildRequest(), buildCode()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(oauthResourceIndicatorValidator);
    }

    @Test
    void should_throw_when_the_resource_indicator_is_refused() {
        when(pkceValidator.verify(VERIFIER, CHALLENGE)).thenReturn(true);
        doThrow(new BusinessException(INVALID_GRANT)).when(oauthResourceIndicatorValidator).validateResourceMatches(anyString(), anyString());

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateAuthorizationCodeGrant(buildRequest(), buildCode()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_check_the_client_and_the_resource_on_a_refresh_grant() {
        OauthTokenRequest request = buildRequest();
        OauthConnectionDto connection = buildConnection();

        oauthTokenRequestValidator.validateRefreshTokenGrant(request, connection);

        verify(oauthResourceIndicatorValidator).validateResourceMatches(RESOURCE, INVALID_GRANT);
        verifyNoInteractions(pkceValidator);
    }

    @Test
    void should_pass_a_refresh_grant_without_a_client_id() {
        OauthTokenRequest request = buildRequest();
        request.setClientId(null);
        OauthConnectionDto connection = buildConnection();

        oauthTokenRequestValidator.validateRefreshTokenGrant(request, connection);

        verify(oauthResourceIndicatorValidator).validateResourceMatches(RESOURCE, INVALID_GRANT);
    }

    @Test
    void should_throw_when_the_refresh_token_belongs_to_another_client() {
        OauthTokenRequest request = buildRequest();
        request.setClientId("client-2");
        OauthConnectionDto connection = buildConnection();

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateRefreshTokenGrant(request, connection))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verifyNoInteractions(oauthResourceIndicatorValidator);
    }

    @Test
    void should_throw_on_a_refresh_grant_for_another_resource() {
        OauthTokenRequest request = buildRequest();
        OauthConnectionDto connection = buildConnection();
        doThrow(new BusinessException(INVALID_GRANT)).when(oauthResourceIndicatorValidator).validateResourceMatches(any(), anyString());

        assertThatThrownBy(() -> oauthTokenRequestValidator.validateRefreshTokenGrant(request, connection))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    private OauthTokenRequest buildRequest() {
        OauthTokenRequest request = new OauthTokenRequest();
        request.setClientId(CLIENT_ID);
        request.setRedirectUri(REDIRECT_URI);
        request.setCodeVerifier(VERIFIER);
        request.setResource(RESOURCE);
        return request;
    }

    private OauthAuthorizationCodeDto buildCode() {
        OauthAuthorizationCodeDto code = new OauthAuthorizationCodeDto();
        code.setClientId(CLIENT_ID);
        code.setRedirectUri(REDIRECT_URI);
        code.setCodeChallenge(CHALLENGE);
        return code;
    }

    private OauthConnectionDto buildConnection() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setClientId(CLIENT_ID);
        return connection;
    }
}
