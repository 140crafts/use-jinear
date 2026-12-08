package co.jinear.core.converter.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.auth.AuthCompleteRequest;
import co.jinear.core.model.request.auth.AuthInitializeRequest;
import co.jinear.core.model.response.auth.AuthInitializeResponse;
import co.jinear.core.model.vo.auth.AuthVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class AuthVoConverterTest extends BaseTest {

    private static final String EMAIL = "user@jinear.test";
    private static final String CSRF = "csrf-1";
    private static final String CODE = "123456";

    private final AuthVoConverter authVoConverter = Mappers.getMapper(AuthVoConverter.class);

    @Test
    void should_map_initialize_request() {
        AuthInitializeRequest authInitializeRequest = new AuthInitializeRequest();
        authInitializeRequest.setEmail(EMAIL);
        authInitializeRequest.setLocale(LocaleType.TR);

        AuthVo authVo = authVoConverter.map(authInitializeRequest);

        assertThat(authVo.getEmail()).isEqualTo(EMAIL);
        assertThat(authVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(authVo.getCsrf()).isNull();
        assertThat(authVo.getCode()).isNull();
        assertThat(authVo.getWebClient()).isFalse();
    }

    @Test
    void should_map_complete_request() {
        AuthCompleteRequest authCompleteRequest = new AuthCompleteRequest();
        authCompleteRequest.setEmail(EMAIL);
        authCompleteRequest.setCsrf(CSRF);
        authCompleteRequest.setCode(CODE);
        authCompleteRequest.setProvider(ProviderType.OTP_MAIL);
        authCompleteRequest.setTimeZone("GMT+03:00");
        authCompleteRequest.setLocale(LocaleType.TR);

        AuthVo authVo = authVoConverter.map(authCompleteRequest);

        assertThat(authVo.getEmail()).isEqualTo(EMAIL);
        assertThat(authVo.getCsrf()).isEqualTo(CSRF);
        assertThat(authVo.getCode()).isEqualTo(CODE);
        assertThat(authVo.getLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_map_initialize_response_without_code_when_vo_has_no_code() {
        AuthVo authVo = new AuthVo();
        authVo.setEmail(EMAIL);
        authVo.setCsrf(CSRF);
        authVo.setLocale(LocaleType.TR);

        AuthInitializeResponse authInitializeResponse = authVoConverter.map(authVo);

        assertThat(authInitializeResponse.getEmail()).isEqualTo(EMAIL);
        assertThat(authInitializeResponse.getCsrf()).isEqualTo(CSRF);
        assertThat(authInitializeResponse.getCode()).isNull();
        assertThat(authInitializeResponse.getPreferredLocaleId()).isNull();
    }
}
