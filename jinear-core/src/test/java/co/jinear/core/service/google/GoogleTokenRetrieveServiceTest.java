package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.google.GoogleToken;
import co.jinear.core.repository.GoogleTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class GoogleTokenRetrieveServiceTest extends BaseTest {

    private static final String GOOGLE_USER_INFO_ID = "google-user-info-id";

    @Mock
    private GoogleTokenRepository googleTokenRepository;

    private GoogleTokenRetrieveService googleTokenRetrieveService;

    @BeforeEach
    void setUp() {
        googleTokenRetrieveService = new GoogleTokenRetrieveService(googleTokenRepository);
    }

    @Test
    void should_return_the_active_token_entity_optional() {
        GoogleToken googleToken = new GoogleToken();
        when(googleTokenRepository.findByGoogleUserInfoIdAndPassiveIdIsNull(GOOGLE_USER_INFO_ID)).thenReturn(Optional.of(googleToken));

        Optional<GoogleToken> result = googleTokenRetrieveService.retrieveEntityOptional(GOOGLE_USER_INFO_ID);

        assertThat(result).containsSame(googleToken);
    }

    @Test
    void should_return_empty_optional_when_no_active_token_exists() {
        when(googleTokenRepository.findByGoogleUserInfoIdAndPassiveIdIsNull(GOOGLE_USER_INFO_ID)).thenReturn(Optional.empty());

        Optional<GoogleToken> result = googleTokenRetrieveService.retrieveEntityOptional(GOOGLE_USER_INFO_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_return_the_active_token_entity() {
        GoogleToken googleToken = new GoogleToken();
        when(googleTokenRepository.findByGoogleUserInfoIdAndPassiveIdIsNull(GOOGLE_USER_INFO_ID)).thenReturn(Optional.of(googleToken));

        GoogleToken result = googleTokenRetrieveService.retrieveEntity(GOOGLE_USER_INFO_ID);

        assertThat(result).isSameAs(googleToken);
    }

    @Test
    void should_throw_not_found_exception_when_no_active_token_exists() {
        when(googleTokenRepository.findByGoogleUserInfoIdAndPassiveIdIsNull(GOOGLE_USER_INFO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> googleTokenRetrieveService.retrieveEntity(GOOGLE_USER_INFO_ID))
                .isInstanceOf(NotFoundException.class);
    }
}
