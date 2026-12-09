package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.google.GoogleToken;
import co.jinear.core.model.vo.google.InitializeOrUpdateGoogleAuthTokenVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeOrUpdateGoogleAuthTokenVoToEntityConverterTest extends BaseTest {

    private static final String GOOGLE_USER_INFO_ID = "google-user-info-id";
    private static final String ACCESS_TOKEN = "new-access-token";
    private static final String REFRESH_TOKEN = "new-refresh-token";
    private static final String ID_TOKEN = "new-id-token";
    private static final String TOKEN_TYPE = "Bearer";
    private static final int EXPIRES_IN_SECONDS = 3600;

    private InitializeOrUpdateGoogleAuthTokenVoToEntityConverter converter;

    @BeforeEach
    void setUp() {
        converter = new InitializeOrUpdateGoogleAuthTokenVoToEntityConverter();
    }

    @Test
    void should_map_every_field_into_a_new_entity_when_none_exists() {
        InitializeOrUpdateGoogleAuthTokenVo vo = buildFullVo();
        ZonedDateTime before = ZonedDateTime.now();

        GoogleToken result = converter.map(vo, Optional.empty());

        ZonedDateTime after = ZonedDateTime.now();
        assertThat(result.getAccessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(result.getRefreshToken()).isEqualTo(REFRESH_TOKEN);
        assertThat(result.getIdToken()).isEqualTo(ID_TOKEN);
        assertThat(result.getTokenType()).isEqualTo(TOKEN_TYPE);
        assertThat(result.getGoogleUserInfoId()).isEqualTo(GOOGLE_USER_INFO_ID);
        assertThat(result.getExpiresAt()).isBetween(before.plusSeconds(EXPIRES_IN_SECONDS), after.plusSeconds(EXPIRES_IN_SECONDS));
    }

    @Test
    void should_update_the_existing_entity_instance() {
        GoogleToken existing = new GoogleToken();
        existing.setAccessToken("old-access-token");
        InitializeOrUpdateGoogleAuthTokenVo vo = buildFullVo();

        GoogleToken result = converter.map(vo, Optional.of(existing));

        assertThat(result).isSameAs(existing);
        assertThat(result.getAccessToken()).isEqualTo(ACCESS_TOKEN);
    }

    @Test
    void should_keep_the_stored_refresh_token_when_the_response_has_none() {
        GoogleToken existing = new GoogleToken();
        existing.setRefreshToken("stored-refresh-token");
        InitializeOrUpdateGoogleAuthTokenVo vo = buildFullVo();
        vo.setRefreshToken(null);

        GoogleToken result = converter.map(vo, Optional.of(existing));

        assertThat(result.getRefreshToken()).isEqualTo("stored-refresh-token");
        assertThat(result.getAccessToken()).isEqualTo(ACCESS_TOKEN);
    }

    @Test
    void should_keep_the_stored_expiry_when_the_response_has_no_expires_in() {
        ZonedDateTime storedExpiry = ZonedDateTime.now().plusDays(1);
        GoogleToken existing = new GoogleToken();
        existing.setExpiresAt(storedExpiry);
        InitializeOrUpdateGoogleAuthTokenVo vo = buildFullVo();
        vo.setExpiresIn(null);

        GoogleToken result = converter.map(vo, Optional.of(existing));

        assertThat(result.getExpiresAt()).isEqualTo(storedExpiry);
    }

    @Test
    void should_leave_fields_empty_when_the_vo_is_empty_and_no_entity_exists() {
        InitializeOrUpdateGoogleAuthTokenVo vo = new InitializeOrUpdateGoogleAuthTokenVo();

        GoogleToken result = converter.map(vo, Optional.empty());

        assertThat(result.getAccessToken()).isNull();
        assertThat(result.getExpiresAt()).isNull();
        assertThat(result.getGoogleUserInfoId()).isNull();
    }

    private InitializeOrUpdateGoogleAuthTokenVo buildFullVo() {
        InitializeOrUpdateGoogleAuthTokenVo vo = new InitializeOrUpdateGoogleAuthTokenVo();
        vo.setGoogleUserInfoId(GOOGLE_USER_INFO_ID);
        vo.setAccessToken(ACCESS_TOKEN);
        vo.setRefreshToken(REFRESH_TOKEN);
        vo.setIdToken(ID_TOKEN);
        vo.setTokenType(TOKEN_TYPE);
        vo.setExpiresIn(EXPIRES_IN_SECONDS);
        return vo;
    }
}
