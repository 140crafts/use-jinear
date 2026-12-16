package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.response.oauth.OauthErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class OauthErrorMapperTest extends BaseTest {

    private final OauthErrorMapper oauthErrorMapper = new OauthErrorMapper();

    @Test
    void should_map_message_keys_to_rfc_error_codes() {
        assertThat(oauthErrorMapper.errorCodeFor("oauth.error.invalid-client")).isEqualTo("invalid_client");
        assertThat(oauthErrorMapper.errorCodeFor("oauth.error.invalid-grant")).isEqualTo("invalid_grant");
        assertThat(oauthErrorMapper.errorCodeFor("oauth.error.registration-disabled")).isEqualTo("invalid_client_metadata");
        assertThat(oauthErrorMapper.errorCodeFor("oauth.error.disabled")).isEqualTo("temporarily_unavailable");
    }

    @Test
    void should_map_any_other_key_to_invalid_request() {
        assertThat(oauthErrorMapper.errorCodeFor("oauth.error.invalid-redirect-uri")).isEqualTo("invalid_request");
        assertThat(oauthErrorMapper.errorCodeFor("something.else")).isEqualTo("invalid_request");
    }

    @Test
    void should_map_a_missing_key_to_invalid_request() {
        String errorCode = oauthErrorMapper.errorCodeFor(null);

        assertThat(errorCode).isEqualTo("invalid_request");
    }

    @Test
    void should_answer_401_for_invalid_client_and_400_for_the_rest() {
        assertThat(oauthErrorMapper.statusFor("invalid_client")).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(oauthErrorMapper.statusFor("invalid_grant")).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(oauthErrorMapper.statusFor("temporarily_unavailable")).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_build_the_error_body() {
        OauthErrorResponse body = oauthErrorMapper.body("invalid_grant", "expired");

        assertThat(body.getError()).isEqualTo("invalid_grant");
        assertThat(body.getErrorDescription()).isEqualTo("expired");
    }
}
