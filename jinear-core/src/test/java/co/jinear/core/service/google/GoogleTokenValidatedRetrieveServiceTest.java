package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.AuthTokenResponseToGoogleAuthTokenVoConverter;
import co.jinear.core.converter.google.GoogleTokenToDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.google.GoogleTokenDto;
import co.jinear.core.model.entity.google.GoogleToken;
import co.jinear.core.model.vo.google.GetRefreshTokenVo;
import co.jinear.core.model.vo.google.InitializeOrUpdateGoogleAuthTokenVo;
import co.jinear.core.system.gcloud.auth.model.response.AuthTokenResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GoogleTokenValidatedRetrieveServiceTest extends BaseTest {

    private static final String GOOGLE_USER_INFO_ID = "google-user-info-id";
    private static final String REFRESH_TOKEN = "stored-refresh-token";

    @Mock
    private GoogleOAuthApiCallerService googleOAuthApiCallerService;
    @Mock
    private GoogleTokenOperationService googleTokenOperationService;
    @Mock
    private GoogleTokenRetrieveService googleTokenRetrieveService;
    @Mock
    private AuthTokenResponseToGoogleAuthTokenVoConverter authTokenResponseToGoogleAuthTokenVoConverter;
    @Mock
    private GoogleTokenToDtoConverter googleTokenToDtoConverter;

    private GoogleTokenValidatedRetrieveService googleTokenValidatedRetrieveService;

    @BeforeEach
    void setUp() {
        googleTokenValidatedRetrieveService = new GoogleTokenValidatedRetrieveService(
                googleOAuthApiCallerService,
                googleTokenOperationService,
                googleTokenRetrieveService,
                authTokenResponseToGoogleAuthTokenVoConverter,
                googleTokenToDtoConverter
        );
    }

    @Test
    void should_return_stored_token_without_refreshing_when_it_has_not_expired() {
        GoogleToken googleToken = buildToken(ZonedDateTime.now().plusMinutes(10));
        GoogleTokenDto googleTokenDto = new GoogleTokenDto();
        when(googleTokenRetrieveService.retrieveEntity(GOOGLE_USER_INFO_ID)).thenReturn(googleToken);
        when(googleTokenToDtoConverter.convert(googleToken)).thenReturn(googleTokenDto);

        GoogleTokenDto result = googleTokenValidatedRetrieveService.retrieveValidatedToken(GOOGLE_USER_INFO_ID);

        assertThat(result).isSameAs(googleTokenDto);
        verifyNoInteractions(googleOAuthApiCallerService, googleTokenOperationService);
    }

    @Test
    void should_refresh_and_store_the_token_when_it_has_expired() {
        GoogleToken googleToken = buildToken(ZonedDateTime.now().minusMinutes(1));
        AuthTokenResponse authTokenResponse = new AuthTokenResponse();
        InitializeOrUpdateGoogleAuthTokenVo googleAuthTokenVo = new InitializeOrUpdateGoogleAuthTokenVo();
        GoogleTokenDto refreshedTokenDto = new GoogleTokenDto();
        when(googleTokenRetrieveService.retrieveEntity(GOOGLE_USER_INFO_ID)).thenReturn(googleToken);
        when(googleOAuthApiCallerService.getRefreshToken(any(GetRefreshTokenVo.class))).thenReturn(authTokenResponse);
        when(authTokenResponseToGoogleAuthTokenVoConverter.convert(authTokenResponse, GOOGLE_USER_INFO_ID)).thenReturn(googleAuthTokenVo);
        when(googleTokenOperationService.initializeOrUpdateGoogleToken(googleAuthTokenVo)).thenReturn(refreshedTokenDto);

        GoogleTokenDto result = googleTokenValidatedRetrieveService.retrieveValidatedToken(GOOGLE_USER_INFO_ID);

        ArgumentCaptor<GetRefreshTokenVo> refreshTokenVoCaptor = ArgumentCaptor.forClass(GetRefreshTokenVo.class);
        verify(googleOAuthApiCallerService).getRefreshToken(refreshTokenVoCaptor.capture());
        GetRefreshTokenVo getRefreshTokenVo = refreshTokenVoCaptor.getValue();
        assertThat(result).isSameAs(refreshedTokenDto);
        assertThat(getRefreshTokenVo.getRefreshToken()).isEqualTo(REFRESH_TOKEN);
        verify(googleTokenToDtoConverter, never()).convert(any(GoogleToken.class));
    }

    @Test
    void should_throw_not_found_exception_when_no_token_is_stored() {
        when(googleTokenRetrieveService.retrieveEntity(GOOGLE_USER_INFO_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> googleTokenValidatedRetrieveService.retrieveValidatedToken(GOOGLE_USER_INFO_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(googleOAuthApiCallerService, googleTokenOperationService);
    }

    private GoogleToken buildToken(ZonedDateTime expiresAt) {
        GoogleToken googleToken = new GoogleToken();
        googleToken.setExpiresAt(expiresAt);
        googleToken.setRefreshToken(REFRESH_TOKEN);
        return googleToken;
    }
}
