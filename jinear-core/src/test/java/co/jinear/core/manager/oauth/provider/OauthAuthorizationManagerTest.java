package co.jinear.core.manager.oauth.provider;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthAuthorizeRequestVoConverter;
import co.jinear.core.converter.oauth.OauthDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthAuthorizationRequestDto;
import co.jinear.core.model.dto.oauth.OauthConsentInfoDto;
import co.jinear.core.model.request.oauth.OauthAuthorizeRequest;
import co.jinear.core.model.request.oauth.OauthConsentRequest;
import co.jinear.core.model.response.oauth.OauthConsentInfoResponse;
import co.jinear.core.model.response.oauth.OauthConsentResponse;
import co.jinear.core.model.vo.oauth.OauthAuthorizeRequestVo;
import co.jinear.core.model.vo.oauth.OauthClientMetadataVo;
import co.jinear.core.model.vo.oauth.OauthErrorVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.oauth.provider.OauthAuthorizationRequestService;
import co.jinear.core.service.oauth.provider.OauthClientService;
import co.jinear.core.service.oauth.provider.OauthConsentService;
import co.jinear.core.service.oauth.provider.OauthScopeService;
import co.jinear.core.validator.oauth.OauthAuthorizeRequestValidator;
import co.jinear.core.validator.oauth.OauthEnabledValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthAuthorizationManagerTest extends BaseTest {

    private static final String REQUEST_ID = "req-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String CLIENT_ID = "https://claude.test/client";
    private static final String REDIRECT_URI = "https://claude.test/callback";
    private static final String CONSENT_URL = "https://jinear.test/oauth/consent?request_id=req-1";
    private static final String DISABLED = "oauth.error.disabled";

    @Mock
    private OauthAuthorizeRequestValidator oauthAuthorizeRequestValidator;
    @Mock
    private OauthEnabledValidator oauthEnabledValidator;
    @Mock
    private OauthClientService oauthClientService;
    @Mock
    private OauthScopeService oauthScopeService;
    @Mock
    private OauthAuthorizationRequestService oauthAuthorizationRequestService;
    @Mock
    private OauthConsentService oauthConsentService;
    @Mock
    private OauthDtoConverter oauthDtoConverter;
    @Mock
    private OauthAuthorizeRequestVoConverter oauthAuthorizeRequestVoConverter;
    @Mock
    private SessionInfoService sessionInfoService;

    private OauthAuthorizationManager oauthAuthorizationManager;

    @BeforeEach
    void setUp() {
        FeProperties feProperties = new FeProperties();
        feProperties.setOauthConsentUrl("https://jinear.test/oauth/consent?request_id={requestId}");
        oauthAuthorizationManager = new OauthAuthorizationManager(
                oauthAuthorizeRequestValidator,
                oauthEnabledValidator,
                oauthClientService,
                oauthScopeService,
                oauthAuthorizationRequestService,
                oauthConsentService,
                oauthDtoConverter,
                oauthAuthorizeRequestVoConverter,
                sessionInfoService,
                feProperties
        );
    }

    @Test
    void should_refuse_authorize_when_the_authorization_server_is_off() {
        OauthAuthorizeRequest request = buildAuthorizeRequest();
        doThrow(new BusinessException(DISABLED)).when(oauthEnabledValidator).validateOauthIsEnabled();

        assertThatThrownBy(() -> oauthAuthorizationManager.authorize(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(DISABLED);
        verifyNoInteractions(oauthAuthorizeRequestValidator);
        verifyNoInteractions(oauthAuthorizationRequestService);
    }

    @Test
    void should_refuse_the_consent_read_when_the_authorization_server_is_off() {
        doThrow(new BusinessException(DISABLED)).when(oauthEnabledValidator).validateOauthIsEnabled();

        assertThatThrownBy(() -> oauthAuthorizationManager.retrieveConsentInfo(REQUEST_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage(DISABLED);
        verifyNoInteractions(oauthAuthorizationRequestService);
    }

    @Test
    void should_refuse_the_consent_answer_when_the_authorization_server_is_off() {
        OauthConsentRequest request = buildConsentRequest(Boolean.TRUE);
        doThrow(new BusinessException(DISABLED)).when(oauthEnabledValidator).validateOauthIsEnabled();

        assertThatThrownBy(() -> oauthAuthorizationManager.submitConsent(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage(DISABLED);
        verifyNoInteractions(sessionInfoService);
        verifyNoInteractions(oauthConsentService);
    }

    @Test
    void should_send_the_user_to_the_consent_screen_when_the_request_is_usable() {
        OauthAuthorizeRequest request = buildAuthorizeRequest();
        OauthAuthorizeRequestVo vo = buildVo();
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthAuthorizationRequestDto parked = new OauthAuthorizationRequestDto();
        parked.setOauthAuthorizationRequestId(REQUEST_ID);
        when(oauthAuthorizeRequestVoConverter.map(request)).thenReturn(vo);
        when(oauthAuthorizeRequestValidator.validateRequestParameters(vo)).thenReturn(Optional.empty());
        when(oauthScopeService.parse("tasks:read")).thenReturn(scopes);
        when(oauthAuthorizationRequestService.initialize(vo, scopes)).thenReturn(parked);

        String redirect = oauthAuthorizationManager.authorize(request);

        assertThat(redirect).isEqualTo(CONSENT_URL);
        InOrder inOrder = Mockito.inOrder(oauthEnabledValidator, oauthAuthorizeRequestValidator, oauthAuthorizationRequestService);
        inOrder.verify(oauthEnabledValidator).validateOauthIsEnabled();
        inOrder.verify(oauthAuthorizeRequestValidator).validateClientAndRedirectUri(vo);
        inOrder.verify(oauthAuthorizeRequestValidator).validateRequestParameters(vo);
        inOrder.verify(oauthAuthorizationRequestService).initialize(vo, scopes);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_request_every_default_scope_when_the_client_asked_for_none() {
        OauthAuthorizeRequest request = buildAuthorizeRequest();
        OauthAuthorizeRequestVo vo = buildVo();
        Set<String> defaults = new LinkedHashSet<>(Set.of("tasks:read", "tasks:write"));
        OauthAuthorizationRequestDto parked = new OauthAuthorizationRequestDto();
        parked.setOauthAuthorizationRequestId(REQUEST_ID);
        when(oauthAuthorizeRequestVoConverter.map(request)).thenReturn(vo);
        when(oauthAuthorizeRequestValidator.validateRequestParameters(vo)).thenReturn(Optional.empty());
        when(oauthScopeService.parse("tasks:read")).thenReturn(new LinkedHashSet<>());
        when(oauthScopeService.defaultScopes()).thenReturn(defaults);
        when(oauthAuthorizationRequestService.initialize(vo, defaults)).thenReturn(parked);

        String redirect = oauthAuthorizationManager.authorize(request);

        assertThat(redirect).isEqualTo(CONSENT_URL);
    }

    @Test
    void should_bounce_a_validator_error_back_to_the_client_as_a_redirect() {
        OauthAuthorizeRequest request = buildAuthorizeRequest();
        OauthAuthorizeRequestVo vo = buildVo();
        when(oauthAuthorizeRequestVoConverter.map(request)).thenReturn(vo);
        when(oauthAuthorizeRequestValidator.validateRequestParameters(vo))
                .thenReturn(Optional.of(new OauthErrorVo("invalid_target", "Wrong resource.")));

        String redirect = oauthAuthorizationManager.authorize(request);

        assertThat(redirect)
                .startsWith("https://claude.test/callback?")
                .contains("error=invalid_target")
                .contains("error_description=Wrong+resource.")
                .contains("state=state-1");
        verifyNoInteractions(oauthAuthorizationRequestService);
    }

    @Test
    void should_not_redirect_to_an_unregistered_redirect_uri() {
        OauthAuthorizeRequest request = buildAuthorizeRequest();
        OauthAuthorizeRequestVo vo = buildVo();
        when(oauthAuthorizeRequestVoConverter.map(request)).thenReturn(vo);
        doThrow(new BusinessException("oauth.error.invalid-redirect-uri")).when(oauthAuthorizeRequestValidator).validateClientAndRedirectUri(vo);

        assertThatThrownBy(() -> oauthAuthorizationManager.authorize(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.invalid-redirect-uri");
        verify(oauthAuthorizeRequestValidator, never()).validateRequestParameters(any(OauthAuthorizeRequestVo.class));
        verifyNoInteractions(oauthAuthorizationRequestService);
    }

    @Test
    void should_retrieve_the_consent_info_of_a_pending_request() {
        OauthAuthorizationRequestDto pending = new OauthAuthorizationRequestDto();
        pending.setClientId(CLIENT_ID);
        OauthClientMetadataVo client = new OauthClientMetadataVo();
        List<String> registeredRedirects = List.of(REDIRECT_URI);
        OauthConsentInfoDto info = new OauthConsentInfoDto();
        when(oauthAuthorizationRequestService.retrievePending(REQUEST_ID)).thenReturn(pending);
        when(oauthClientService.resolveForAuthorization(CLIENT_ID)).thenReturn(client);
        when(oauthClientService.redirectUrisOf(client)).thenReturn(registeredRedirects);
        when(oauthDtoConverter.convert(pending, client, registeredRedirects)).thenReturn(info);

        OauthConsentInfoResponse response = oauthAuthorizationManager.retrieveConsentInfo(REQUEST_ID);

        assertThat(response.getOauthConsentInfoDto()).isSameAs(info);
    }

    @Test
    void should_grant_the_consent_when_the_user_approves() {
        OauthConsentRequest request = buildConsentRequest(Boolean.TRUE);
        OauthAuthorizationRequestDto pending = new OauthAuthorizationRequestDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(oauthAuthorizationRequestService.retrievePending(REQUEST_ID)).thenReturn(pending);
        when(oauthConsentService.grant(pending, ACCOUNT_ID)).thenReturn("https://claude.test/callback?code=abc");

        OauthConsentResponse response = oauthAuthorizationManager.submitConsent(request);

        assertThat(response.getRedirectUrl()).isEqualTo("https://claude.test/callback?code=abc");
        verify(oauthConsentService, never()).deny(any(OauthAuthorizationRequestDto.class), any(String.class));
    }

    @Test
    void should_deny_the_consent_when_the_user_declines() {
        OauthConsentRequest request = buildConsentRequest(Boolean.FALSE);
        OauthAuthorizationRequestDto pending = new OauthAuthorizationRequestDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(oauthAuthorizationRequestService.retrievePending(REQUEST_ID)).thenReturn(pending);
        when(oauthConsentService.deny(pending, ACCOUNT_ID)).thenReturn("https://claude.test/callback?error=access_denied");

        OauthConsentResponse response = oauthAuthorizationManager.submitConsent(request);

        assertThat(response.getRedirectUrl()).isEqualTo("https://claude.test/callback?error=access_denied");
        verify(oauthConsentService, never()).grant(any(OauthAuthorizationRequestDto.class), any(String.class));
    }

    @Test
    void should_deny_the_consent_when_no_decision_is_given() {
        OauthConsentRequest request = buildConsentRequest(null);
        OauthAuthorizationRequestDto pending = new OauthAuthorizationRequestDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(oauthAuthorizationRequestService.retrievePending(REQUEST_ID)).thenReturn(pending);
        when(oauthConsentService.deny(pending, ACCOUNT_ID)).thenReturn("https://claude.test/callback?error=access_denied");

        oauthAuthorizationManager.submitConsent(request);

        verify(oauthConsentService, never()).grant(any(OauthAuthorizationRequestDto.class), any(String.class));
    }

    @Test
    void should_not_answer_a_request_that_is_not_pending() {
        OauthConsentRequest request = buildConsentRequest(Boolean.TRUE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(oauthAuthorizationRequestService.retrievePending(REQUEST_ID))
                .thenThrow(new BusinessException("oauth.error.authorization-request-already-used"));

        assertThatThrownBy(() -> oauthAuthorizationManager.submitConsent(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.authorization-request-already-used");
        verifyNoInteractions(oauthConsentService);
    }

    private OauthAuthorizeRequest buildAuthorizeRequest() {
        OauthAuthorizeRequest request = new OauthAuthorizeRequest();
        request.setResponseType("code");
        request.setClientId(CLIENT_ID);
        request.setRedirectUri(REDIRECT_URI);
        request.setScope("tasks:read");
        request.setState("state-1");
        request.setCodeChallenge("a-challenge");
        request.setCodeChallengeMethod("S256");
        request.setResource("https://api.jinear.test/mcp");
        return request;
    }

    private OauthAuthorizeRequestVo buildVo() {
        return OauthAuthorizeRequestVo.builder()
                .responseType("code")
                .clientId(CLIENT_ID)
                .redirectUri(REDIRECT_URI)
                .scope("tasks:read")
                .state("state-1")
                .codeChallenge("a-challenge")
                .codeChallengeMethod("S256")
                .resource("https://api.jinear.test/mcp")
                .build();
    }

    private OauthConsentRequest buildConsentRequest(Boolean approved) {
        OauthConsentRequest request = new OauthConsentRequest();
        request.setRequestId(REQUEST_ID);
        request.setApproved(approved);
        return request;
    }
}
