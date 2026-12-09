package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.AuthTokenResponseToGoogleAuthTokenVoConverter;
import co.jinear.core.converter.google.GoogleScopeConverter;
import co.jinear.core.converter.google.TokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.google.GoogleHandleTokenDto;
import co.jinear.core.model.dto.google.GoogleTokenDto;
import co.jinear.core.model.dto.google.GoogleTokenScopeDto;
import co.jinear.core.model.dto.google.GoogleUserInfoDto;
import co.jinear.core.model.enumtype.google.GoogleScopeType;
import co.jinear.core.model.enumtype.google.UserConsentPurposeType;
import co.jinear.core.model.vo.google.GetAuthTokenVo;
import co.jinear.core.model.vo.google.InitializeGoogleTokenScopeVo;
import co.jinear.core.model.vo.google.InitializeOrUpdateGoogleAuthTokenVo;
import co.jinear.core.model.vo.google.InitializeOrUpdateTokenInfoVo;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.gcloud.auth.model.response.AuthTokenResponse;
import co.jinear.core.system.gcloud.auth.model.response.TokenInfoResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GoogleCallbackHandlerServiceTest extends BaseTest {

    private static final String CODE = "google-code";
    private static final String SCOPES = "openid email profile";
    private static final String ID_TOKEN = "google-id-token";
    private static final String GOOGLE_USER_INFO_ID = "google-user-info-id";
    private static final String GOOGLE_TOKEN_ID = "google-token-id";
    private static final String PASSIVE_ID = "scope-deletion-passive-id";
    private static final String EMAIL_VERIFIED = "true";
    private static final String EMAIL_NOT_VERIFIED = "false";

    @Mock
    private GoogleOAuthApiCallerService googleOAuthApiCallerService;
    @Mock
    private GoogleUserInfoOperationService googleUserInfoOperationService;
    @Mock
    private GoogleTokenOperationService googleTokenOperationService;
    @Mock
    private GoogleTokenScopeOperationService googleTokenScopeOperationService;
    @Mock
    private TokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter tokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter;
    @Mock
    private AuthTokenResponseToGoogleAuthTokenVoConverter authTokenResponseToGoogleAuthTokenVoConverter;
    @Mock
    private PassiveService passiveService;
    @Mock
    private GoogleScopeConverter googleScopeConverter;

    private GoogleCallbackHandlerService googleCallbackHandlerService;

    private AuthTokenResponse authTokenResponse;
    private TokenInfoResponse tokenInfoResponse;
    private InitializeOrUpdateTokenInfoVo initializeOrUpdateTokenInfoVo;
    private InitializeOrUpdateGoogleAuthTokenVo initializeOrUpdateGoogleAuthTokenVo;
    private GoogleUserInfoDto googleUserInfoDto;
    private List<InitializeGoogleTokenScopeVo> scopeVos;

    @BeforeEach
    void setUp() {
        googleCallbackHandlerService = new GoogleCallbackHandlerService(
                googleOAuthApiCallerService,
                googleUserInfoOperationService,
                googleTokenOperationService,
                googleTokenScopeOperationService,
                tokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter,
                authTokenResponseToGoogleAuthTokenVoConverter,
                passiveService,
                googleScopeConverter
        );

        authTokenResponse = new AuthTokenResponse();
        authTokenResponse.setIdToken(ID_TOKEN);
        tokenInfoResponse = new TokenInfoResponse();
        tokenInfoResponse.setEmailVerified(EMAIL_VERIFIED);
        initializeOrUpdateTokenInfoVo = new InitializeOrUpdateTokenInfoVo();
        initializeOrUpdateGoogleAuthTokenVo = new InitializeOrUpdateGoogleAuthTokenVo();
        googleUserInfoDto = new GoogleUserInfoDto();
        googleUserInfoDto.setGoogleUserInfoId(GOOGLE_USER_INFO_ID);
        scopeVos = List.of(new InitializeGoogleTokenScopeVo(GOOGLE_TOKEN_ID, GoogleScopeType.OPEN_ID));
    }

    private void stubSuccessfulExchange() {
        when(googleOAuthApiCallerService.getToken(any(GetAuthTokenVo.class))).thenReturn(authTokenResponse);
        when(googleOAuthApiCallerService.tokenInfo(ID_TOKEN)).thenReturn(tokenInfoResponse);
        when(tokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter.convert(tokenInfoResponse)).thenReturn(initializeOrUpdateTokenInfoVo);
        when(googleUserInfoOperationService.initializeOrUpdateGoogleUserInfo(initializeOrUpdateTokenInfoVo)).thenReturn(googleUserInfoDto);
        when(authTokenResponseToGoogleAuthTokenVoConverter.convert(authTokenResponse, GOOGLE_USER_INFO_ID)).thenReturn(initializeOrUpdateGoogleAuthTokenVo);
        when(googleScopeConverter.convertToInitializeGoogleTokenScopeVo(GOOGLE_TOKEN_ID, SCOPES)).thenReturn(scopeVos);
    }

    @Test
    void should_exchange_code_with_the_given_consent_purpose() {
        stubSuccessfulExchange();
        GoogleTokenDto googleTokenDto = buildGoogleTokenDto(null);
        when(googleTokenOperationService.initializeOrUpdateGoogleToken(initializeOrUpdateGoogleAuthTokenVo)).thenReturn(googleTokenDto);

        googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.ATTACH_CALENDAR);

        ArgumentCaptor<GetAuthTokenVo> getAuthTokenVoCaptor = ArgumentCaptor.forClass(GetAuthTokenVo.class);
        verify(googleOAuthApiCallerService).getToken(getAuthTokenVoCaptor.capture());
        GetAuthTokenVo getAuthTokenVo = getAuthTokenVoCaptor.getValue();
        assertThat(getAuthTokenVo.getCode()).isEqualTo(CODE);
        assertThat(getAuthTokenVo.getUserConsentPurposeType()).isEqualTo(UserConsentPurposeType.ATTACH_CALENDAR);
    }

    @Test
    void should_initialize_scopes_without_passive_id_when_token_has_no_scopes() {
        stubSuccessfulExchange();
        GoogleTokenDto googleTokenDto = buildGoogleTokenDto(null);
        when(googleTokenOperationService.initializeOrUpdateGoogleToken(initializeOrUpdateGoogleAuthTokenVo)).thenReturn(googleTokenDto);

        GoogleHandleTokenDto result = googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN);

        assertThat(result.getGoogleUserInfoDto()).isSameAs(googleUserInfoDto);
        assertThat(result.getPassiveIdForScopeDeletion()).isNull();
        verifyNoInteractions(passiveService);
        verify(googleTokenScopeOperationService, never()).removeAllWithGoogleTokenId(any(String.class), any(String.class));
        verify(googleTokenScopeOperationService).initializeAll(scopeVos);
    }

    @Test
    void should_initialize_scopes_without_passive_id_when_token_scopes_are_empty() {
        stubSuccessfulExchange();
        GoogleTokenDto googleTokenDto = buildGoogleTokenDto(Set.of());
        when(googleTokenOperationService.initializeOrUpdateGoogleToken(initializeOrUpdateGoogleAuthTokenVo)).thenReturn(googleTokenDto);

        GoogleHandleTokenDto result = googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN);

        assertThat(result.getPassiveIdForScopeDeletion()).isNull();
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_remove_existing_scopes_before_initializing_new_ones() {
        stubSuccessfulExchange();
        GoogleTokenScopeDto existingScope = new GoogleTokenScopeDto();
        GoogleTokenDto googleTokenDto = buildGoogleTokenDto(Set.of(existingScope));
        when(googleTokenOperationService.initializeOrUpdateGoogleToken(initializeOrUpdateGoogleAuthTokenVo)).thenReturn(googleTokenDto);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        GoogleHandleTokenDto result = googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN);

        assertThat(result.getPassiveIdForScopeDeletion()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(googleTokenScopeOperationService);
        inOrder.verify(googleTokenScopeOperationService).removeAllWithGoogleTokenId(GOOGLE_TOKEN_ID, PASSIVE_ID);
        inOrder.verify(googleTokenScopeOperationService).initializeAll(scopeVos);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_continue_when_token_exchange_fails() {
        when(googleOAuthApiCallerService.getToken(any(GetAuthTokenVo.class))).thenThrow(new IllegalStateException("google is down"));

        assertThatThrownBy(() -> googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(googleUserInfoOperationService, googleTokenOperationService, googleTokenScopeOperationService);
    }

    @Test
    void should_refuse_login_and_store_nothing_when_google_email_is_not_verified() {
        tokenInfoResponse.setEmailVerified(EMAIL_NOT_VERIFIED);
        when(googleOAuthApiCallerService.getToken(any(GetAuthTokenVo.class))).thenReturn(authTokenResponse);
        when(googleOAuthApiCallerService.tokenInfo(ID_TOKEN)).thenReturn(tokenInfoResponse);

        assertThatThrownBy(() -> googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(googleUserInfoOperationService, googleTokenOperationService, googleTokenScopeOperationService);
    }

    @Test
    void should_refuse_login_when_google_does_not_tell_whether_email_is_verified() {
        tokenInfoResponse.setEmailVerified(null);
        when(googleOAuthApiCallerService.getToken(any(GetAuthTokenVo.class))).thenReturn(authTokenResponse);
        when(googleOAuthApiCallerService.tokenInfo(ID_TOKEN)).thenReturn(tokenInfoResponse);

        assertThatThrownBy(() -> googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.LOGIN))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(googleUserInfoOperationService, googleTokenOperationService, googleTokenScopeOperationService);
    }

    @Test
    void should_attach_calendar_when_google_email_is_not_verified() {
        tokenInfoResponse.setEmailVerified(EMAIL_NOT_VERIFIED);
        stubSuccessfulExchange();
        GoogleTokenDto googleTokenDto = buildGoogleTokenDto(null);
        when(googleTokenOperationService.initializeOrUpdateGoogleToken(initializeOrUpdateGoogleAuthTokenVo)).thenReturn(googleTokenDto);

        GoogleHandleTokenDto result = googleCallbackHandlerService.handleToken(CODE, SCOPES, UserConsentPurposeType.ATTACH_CALENDAR);

        assertThat(result.getGoogleUserInfoDto()).isSameAs(googleUserInfoDto);
        verify(googleTokenScopeOperationService).initializeAll(scopeVos);
    }

    private GoogleTokenDto buildGoogleTokenDto(Set<GoogleTokenScopeDto> scopes) {
        GoogleTokenDto googleTokenDto = new GoogleTokenDto();
        googleTokenDto.setGoogleTokenId(GOOGLE_TOKEN_ID);
        googleTokenDto.setScopes(scopes);
        return googleTokenDto;
    }
}
