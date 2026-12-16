package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.google.GoogleTokenDto;
import co.jinear.core.model.entity.google.GoogleToken;
import co.jinear.core.model.entity.google.GoogleTokenScope;
import co.jinear.core.model.enumtype.google.GoogleScopeType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleTokenToDtoConverterTest extends BaseTest {

    @Test
    void should_map_token_fields_and_scopes() {
        GoogleTokenToDtoConverter converter = Mappers.getMapper(GoogleTokenToDtoConverter.class);
        ZonedDateTime expiresAt = ZonedDateTime.now().plusHours(1);
        GoogleTokenScope scope = new GoogleTokenScope();
        scope.setGoogleTokenId("google-token-id");
        scope.setScope(GoogleScopeType.CALENDAR);
        GoogleToken googleToken = new GoogleToken();
        googleToken.setGoogleTokenId("google-token-id");
        googleToken.setExpiresAt(expiresAt);
        googleToken.setAccessToken("access-token");
        googleToken.setRefreshToken("refresh-token");
        googleToken.setIdToken("id-token");
        googleToken.setTokenType("Bearer");
        googleToken.setGoogleUserInfoId("google-user-info-id");
        googleToken.setScopes(Set.of(scope));

        GoogleTokenDto result = converter.convert(googleToken);

        assertThat(result.getGoogleTokenId()).isEqualTo("google-token-id");
        assertThat(result.getExpiresAt()).isEqualTo(expiresAt);
        assertThat(result.getAccessToken()).isEqualTo("access-token");
        assertThat(result.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(result.getIdToken()).isEqualTo("id-token");
        assertThat(result.getTokenType()).isEqualTo("Bearer");
        assertThat(result.getGoogleUserInfoId()).isEqualTo("google-user-info-id");
        assertThat(result.getScopes()).hasSize(1);
        assertThat(result.getScopes().iterator().next().getScope()).isEqualTo(GoogleScopeType.CALENDAR);
    }
}
