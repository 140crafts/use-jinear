package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.google.GoogleScopeType;
import co.jinear.core.model.vo.google.InitializeGoogleTokenScopeVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleScopeConverterTest extends BaseTest {

    private static final String GOOGLE_TOKEN_ID = "google-token-id";

    private GoogleScopeConverter googleScopeConverter;

    @BeforeEach
    void setUp() {
        googleScopeConverter = new GoogleScopeConverter();
    }

    @Test
    void should_convert_short_scope_names() {
        List<GoogleScopeType> result = googleScopeConverter.convert("openid email profile");

        assertThat(result).containsExactly(GoogleScopeType.OPEN_ID, GoogleScopeType.USERINFO_EMAIL, GoogleScopeType.USERINFO_PROFILE);
    }

    @Test
    void should_convert_full_scope_urls() {
        String scopes = "https://www.googleapis.com/auth/userinfo.email https://www.googleapis.com/auth/calendar.events";

        List<GoogleScopeType> result = googleScopeConverter.convert(scopes);

        assertThat(result).containsExactly(GoogleScopeType.USERINFO_EMAIL, GoogleScopeType.CALENDAR_EVENTS);
    }

    @Test
    void should_convert_a_single_scope() {
        List<GoogleScopeType> result = googleScopeConverter.convert("openid");

        assertThat(result).containsExactly(GoogleScopeType.OPEN_ID);
    }

    @Test
    void should_skip_a_scope_that_jinear_does_not_know() {
        List<GoogleScopeType> result = googleScopeConverter.convert("openid https://www.googleapis.com/auth/gmail.readonly email");

        assertThat(result).containsExactly(GoogleScopeType.OPEN_ID, GoogleScopeType.USERINFO_EMAIL);
    }

    @Test
    void should_throw_when_scopes_are_null() {
        assertThatThrownBy(() -> googleScopeConverter.convert(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void should_convert_to_initialize_vos_that_carry_the_token_id() {
        List<InitializeGoogleTokenScopeVo> result = googleScopeConverter.convertToInitializeGoogleTokenScopeVo(GOOGLE_TOKEN_ID, "openid https://www.googleapis.com/auth/calendar");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getGoogleTokenId()).isEqualTo(GOOGLE_TOKEN_ID);
        assertThat(result.get(0).getScope()).isEqualTo(GoogleScopeType.OPEN_ID);
        assertThat(result.get(1).getGoogleTokenId()).isEqualTo(GOOGLE_TOKEN_ID);
        assertThat(result.get(1).getScope()).isEqualTo(GoogleScopeType.CALENDAR);
    }
}
