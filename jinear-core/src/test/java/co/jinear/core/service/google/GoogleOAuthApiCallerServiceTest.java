package co.jinear.core.service.google;

import co.jinear.core.config.properties.GCloudProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GenerateUserConsentUrlVoToUrlConverter;
import co.jinear.core.converter.google.GoogleTokenVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.vo.google.GenerateUserConsentUrlVo;
import co.jinear.core.model.vo.google.GetAuthTokenVo;
import co.jinear.core.model.vo.google.GetRefreshTokenVo;
import co.jinear.core.system.gcloud.auth.GoogleAuthClient;
import co.jinear.core.system.gcloud.auth.model.request.GoogleAuthTokenRequest;
import co.jinear.core.system.gcloud.auth.model.request.GoogleRefreshTokenRequest;
import co.jinear.core.system.gcloud.auth.model.response.AuthTokenResponse;
import co.jinear.core.system.gcloud.auth.model.response.TokenInfoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleOAuthApiCallerServiceTest extends BaseTest {

    private static final String CLIENT_ID = "jinear-client-id";
    private static final String OTHER_CLIENT_ID = "another-client-id";
    private static final String ID_TOKEN = "google-id-token";
    private static final String CONSENT_URL = "https://accounts.google.com/o/oauth2/auth?client_id=jinear-client-id";

    @Mock
    private GoogleAuthClient googleAuthClient;
    @Mock
    private GenerateUserConsentUrlVoToUrlConverter generateUserConsentUrlVoToUrlConverter;
    @Mock
    private GoogleTokenVoConverter googleTokenVoConverter;

    private GCloudProperties gCloudProperties;
    private GoogleOAuthApiCallerService googleOAuthApiCallerService;

    @BeforeEach
    void setUp() {
        gCloudProperties = new GCloudProperties();
        gCloudProperties.setOauthClientId(CLIENT_ID);
        googleOAuthApiCallerService = new GoogleOAuthApiCallerService(
                gCloudProperties,
                googleAuthClient,
                generateUserConsentUrlVoToUrlConverter,
                googleTokenVoConverter
        );
    }

    @Test
    void should_return_the_consent_url_built_by_the_converter() {
        GenerateUserConsentUrlVo generateUserConsentUrlVo = new GenerateUserConsentUrlVo();
        when(generateUserConsentUrlVoToUrlConverter.convert(generateUserConsentUrlVo)).thenReturn(CONSENT_URL);

        String consentUrl = googleOAuthApiCallerService.generateUserConsentUrl(generateUserConsentUrlVo);

        assertThat(consentUrl).isEqualTo(CONSENT_URL);
    }

    @Test
    void should_exchange_the_code_with_the_request_built_by_the_converter() {
        GetAuthTokenVo getAuthTokenVo = new GetAuthTokenVo();
        GoogleAuthTokenRequest googleAuthTokenRequest = new GoogleAuthTokenRequest();
        AuthTokenResponse authTokenResponse = new AuthTokenResponse();
        when(googleTokenVoConverter.convert(getAuthTokenVo)).thenReturn(googleAuthTokenRequest);
        when(googleAuthClient.getToken(googleAuthTokenRequest)).thenReturn(authTokenResponse);

        AuthTokenResponse result = googleOAuthApiCallerService.getToken(getAuthTokenVo);

        assertThat(result).isSameAs(authTokenResponse);
    }

    @Test
    void should_refresh_the_token_with_the_request_built_by_the_converter() {
        GetRefreshTokenVo getRefreshTokenVo = new GetRefreshTokenVo();
        GoogleRefreshTokenRequest googleRefreshTokenRequest = new GoogleRefreshTokenRequest();
        AuthTokenResponse authTokenResponse = new AuthTokenResponse();
        when(googleTokenVoConverter.convert(getRefreshTokenVo)).thenReturn(googleRefreshTokenRequest);
        when(googleAuthClient.refreshToken(googleRefreshTokenRequest)).thenReturn(authTokenResponse);

        AuthTokenResponse result = googleOAuthApiCallerService.getRefreshToken(getRefreshTokenVo);

        assertThat(result).isSameAs(authTokenResponse);
    }

    @Test
    void should_return_token_info_when_audience_is_the_jinear_client() {
        TokenInfoResponse tokenInfoResponse = new TokenInfoResponse();
        tokenInfoResponse.setAud(CLIENT_ID);
        when(googleAuthClient.tokenInfo(ID_TOKEN)).thenReturn(tokenInfoResponse);

        TokenInfoResponse result = googleOAuthApiCallerService.tokenInfo(ID_TOKEN);

        assertThat(result).isSameAs(tokenInfoResponse);
        verify(googleAuthClient).tokenInfo(ID_TOKEN);
    }

    @Test
    void should_throw_no_access_exception_when_audience_is_another_client() {
        TokenInfoResponse tokenInfoResponse = new TokenInfoResponse();
        tokenInfoResponse.setAud(OTHER_CLIENT_ID);
        when(googleAuthClient.tokenInfo(ID_TOKEN)).thenReturn(tokenInfoResponse);

        assertThatThrownBy(() -> googleOAuthApiCallerService.tokenInfo(ID_TOKEN))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_no_access_exception_when_audience_is_missing() {
        TokenInfoResponse tokenInfoResponse = new TokenInfoResponse();
        when(googleAuthClient.tokenInfo(ID_TOKEN)).thenReturn(tokenInfoResponse);

        assertThatThrownBy(() -> googleOAuthApiCallerService.tokenInfo(ID_TOKEN))
                .isInstanceOf(NoAccessException.class);
    }
}
