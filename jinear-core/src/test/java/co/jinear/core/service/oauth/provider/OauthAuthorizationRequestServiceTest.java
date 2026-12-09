package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthAuthorizationRequestDto;
import co.jinear.core.model.entity.oauth.OauthAuthorizationRequest;
import co.jinear.core.model.vo.oauth.OauthAuthorizeRequestVo;
import co.jinear.core.repository.oauth.OauthAuthorizationRequestRepository;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthAuthorizationRequestServiceTest extends BaseTest {

    private static final String REQUEST_ID = "request-1";

    @Mock
    private OauthAuthorizationRequestRepository oauthAuthorizationRequestRepository;
    @Mock
    private OauthScopeService oauthScopeService;
    @Mock
    private OauthDtoConverter oauthDtoConverter;

    private OauthAuthorizationRequestService oauthAuthorizationRequestService;

    @BeforeEach
    void setUp() {
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setAuthorizationRequestValidityMinutes(10);
        oauthAuthorizationRequestService = new OauthAuthorizationRequestService(
                oauthAuthorizationRequestRepository,
                oauthProperties,
                oauthScopeService,
                oauthDtoConverter
        );
    }

    @Test
    void should_park_the_request_with_its_scopes_and_a_ten_minute_expiry() {
        OauthAuthorizeRequestVo vo = OauthAuthorizeRequestVo.builder()
                .clientId("client-1")
                .redirectUri("https://claude.ai/cb")
                .state("state-1")
                .codeChallenge("challenge")
                .codeChallengeMethod("S256")
                .resource("https://api.jinear.test/mcp")
                .build();
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthAuthorizationRequestDto requestDto = new OauthAuthorizationRequestDto();
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read");
        when(oauthAuthorizationRequestRepository.save(any(OauthAuthorizationRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(oauthDtoConverter.convertRequest(any(OauthAuthorizationRequest.class))).thenReturn(requestDto);
        Date before = DateHelper.now();

        OauthAuthorizationRequestDto parked = oauthAuthorizationRequestService.initialize(vo, scopes);

        assertThat(parked).isSameAs(requestDto);
        ArgumentCaptor<OauthAuthorizationRequest> captor = ArgumentCaptor.forClass(OauthAuthorizationRequest.class);
        verify(oauthAuthorizationRequestRepository).save(captor.capture());
        OauthAuthorizationRequest saved = captor.getValue();
        assertThat(saved.getClientId()).isEqualTo("client-1");
        assertThat(saved.getRedirectUri()).isEqualTo("https://claude.ai/cb");
        assertThat(saved.getScope()).isEqualTo("tasks:read");
        assertThat(saved.getState()).isEqualTo("state-1");
        assertThat(saved.getCodeChallenge()).isEqualTo("challenge");
        assertThat(saved.getCodeChallengeMethod()).isEqualTo("S256");
        assertThat(saved.getResource()).isEqualTo("https://api.jinear.test/mcp");
        assertThat(saved.getCompletedAt()).isNull();
        assertThat(saved.getExpiresAt()).isAfter(DateHelper.addMinutes(before, 9)).isBefore(DateHelper.addMinutes(DateHelper.now(), 11));
    }

    @Test
    void should_retrieve_a_pending_request() {
        OauthAuthorizationRequest request = buildRequest(null, DateHelper.addMinutes(DateHelper.now(), 5));
        OauthAuthorizationRequestDto requestDto = new OauthAuthorizationRequestDto();
        when(oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(REQUEST_ID)).thenReturn(Optional.of(request));
        when(oauthDtoConverter.convertRequest(request)).thenReturn(requestDto);

        OauthAuthorizationRequestDto retrieved = oauthAuthorizationRequestService.retrievePending(REQUEST_ID);

        assertThat(retrieved).isSameAs(requestDto);
    }

    @Test
    void should_refuse_an_unknown_request() {
        when(oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(REQUEST_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthAuthorizationRequestService.retrievePending(REQUEST_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.unknown-authorization-request");
    }

    @Test
    void should_refuse_a_request_that_was_already_answered() {
        OauthAuthorizationRequest request = buildRequest(DateHelper.now(), DateHelper.addMinutes(DateHelper.now(), 5));
        when(oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(REQUEST_ID)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> oauthAuthorizationRequestService.retrievePending(REQUEST_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.authorization-request-already-used");
        verify(oauthDtoConverter, never()).convertRequest(any(OauthAuthorizationRequest.class));
    }

    @Test
    void should_refuse_an_expired_request() {
        OauthAuthorizationRequest request = buildRequest(null, DateHelper.substractMinutes(DateHelper.now(), 1));
        when(oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(REQUEST_ID)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> oauthAuthorizationRequestService.retrievePending(REQUEST_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.authorization-request-expired");
    }

    @Test
    void should_complete_a_request() {
        OauthAuthorizationRequest request = buildRequest(null, DateHelper.addMinutes(DateHelper.now(), 5));
        when(oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(REQUEST_ID)).thenReturn(Optional.of(request));

        oauthAuthorizationRequestService.complete(REQUEST_ID);

        assertThat(request.getCompletedAt()).isNotNull();
        verify(oauthAuthorizationRequestRepository).save(request);
    }

    @Test
    void should_refuse_completing_an_unknown_request() {
        when(oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(REQUEST_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthAuthorizationRequestService.complete(REQUEST_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.unknown-authorization-request");
        verify(oauthAuthorizationRequestRepository, never()).save(any(OauthAuthorizationRequest.class));
    }

    @Test
    void should_purge_the_requests_that_expired_before_the_cutoff() {
        Date cutoff = DateHelper.now();
        when(oauthAuthorizationRequestRepository.deleteAllExpiredBefore(cutoff)).thenReturn(5);

        int purged = oauthAuthorizationRequestService.purgeExpiredBefore(cutoff);

        assertThat(purged).isEqualTo(5);
    }

    private OauthAuthorizationRequest buildRequest(Date completedAt, Date expiresAt) {
        OauthAuthorizationRequest request = new OauthAuthorizationRequest();
        request.setOauthAuthorizationRequestId(REQUEST_ID);
        request.setCompletedAt(completedAt);
        request.setExpiresAt(expiresAt);
        return request;
    }
}
