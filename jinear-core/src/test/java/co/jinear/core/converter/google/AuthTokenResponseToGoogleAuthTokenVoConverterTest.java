package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.google.InitializeOrUpdateGoogleAuthTokenVo;
import co.jinear.core.system.gcloud.auth.model.response.AuthTokenResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class AuthTokenResponseToGoogleAuthTokenVoConverterTest extends BaseTest {

    @Test
    void should_map_response_fields_and_the_google_user_info_id() {
        AuthTokenResponseToGoogleAuthTokenVoConverter converter = Mappers.getMapper(AuthTokenResponseToGoogleAuthTokenVoConverter.class);
        AuthTokenResponse response = new AuthTokenResponse();
        response.setAccessToken("access-token");
        response.setExpiresIn(3600);
        response.setRefreshToken("refresh-token");
        response.setScope("openid email");
        response.setTokenType("Bearer");
        response.setIdToken("id-token");

        InitializeOrUpdateGoogleAuthTokenVo result = converter.convert(response, "google-user-info-id");

        assertThat(result.getGoogleUserInfoId()).isEqualTo("google-user-info-id");
        assertThat(result.getAccessToken()).isEqualTo("access-token");
        assertThat(result.getExpiresIn()).isEqualTo(3600);
        assertThat(result.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(result.getScope()).isEqualTo("openid email");
        assertThat(result.getTokenType()).isEqualTo("Bearer");
        assertThat(result.getIdToken()).isEqualTo("id-token");
    }
}
