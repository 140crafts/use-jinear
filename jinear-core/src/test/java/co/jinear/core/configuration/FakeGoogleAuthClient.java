package co.jinear.core.configuration;

import co.jinear.core.system.gcloud.auth.GoogleAuthClient;
import co.jinear.core.system.gcloud.auth.model.request.GoogleAuthTokenRequest;
import co.jinear.core.system.gcloud.auth.model.request.GoogleRefreshTokenRequest;
import co.jinear.core.system.gcloud.auth.model.response.AuthTokenResponse;
import co.jinear.core.system.gcloud.auth.model.response.TokenInfoResponse;

public class FakeGoogleAuthClient implements GoogleAuthClient {

    private static final String ACCESS_TOKEN = "it-google-access-token";
    private static final String REFRESH_TOKEN = "it-google-refresh-token";
    private static final String ID_TOKEN = "it-google-id-token";
    private static final String SCOPE = "openid email profile";
    private static final String TOKEN_TYPE = "Bearer";
    private static final int EXPIRES_IN_SECONDS = 3600;

    private TokenInfoResponse tokenInfoResponse;
    private int tokenExchangeCount;

    public void returnTokenInfo(TokenInfoResponse tokenInfoResponse) {
        this.tokenInfoResponse = tokenInfoResponse;
    }

    public void reset() {
        tokenInfoResponse = null;
        tokenExchangeCount = 0;
    }

    public int countTokenExchanges() {
        return tokenExchangeCount;
    }

    @Override
    public AuthTokenResponse getToken(GoogleAuthTokenRequest request) {
        tokenExchangeCount++;
        return buildAuthTokenResponse();
    }

    @Override
    public AuthTokenResponse refreshToken(GoogleRefreshTokenRequest request) {
        return buildAuthTokenResponse();
    }

    @Override
    public TokenInfoResponse tokenInfo(String idToken) {
        return tokenInfoResponse;
    }

    private AuthTokenResponse buildAuthTokenResponse() {
        AuthTokenResponse authTokenResponse = new AuthTokenResponse();
        authTokenResponse.setAccessToken(ACCESS_TOKEN);
        authTokenResponse.setRefreshToken(REFRESH_TOKEN);
        authTokenResponse.setIdToken(ID_TOKEN);
        authTokenResponse.setScope(SCOPE);
        authTokenResponse.setTokenType(TOKEN_TYPE);
        authTokenResponse.setExpiresIn(EXPIRES_IN_SECONDS);
        return authTokenResponse;
    }
}
