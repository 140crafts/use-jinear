package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.oauth.OauthAuthorizationRequestDto;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthConsentServiceTest extends BaseTest {

    private static final String REQUEST_ID = "request-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String CLIENT_ID = "client-1";
    private static final String CONNECTION_ID = "connection-1";

    @Mock
    private OauthClientService oauthClientService;
    @Mock
    private OauthScopeService oauthScopeService;
    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private OauthAuthorizationCodeService oauthAuthorizationCodeService;
    @Mock
    private OauthAuthorizationRequestService oauthAuthorizationRequestService;

    private OauthConsentService oauthConsentService;

    @BeforeEach
    void setUp() {
        oauthConsentService = new OauthConsentService(
                oauthClientService,
                oauthScopeService,
                oauthConnectionService,
                oauthAuthorizationCodeService,
                oauthAuthorizationRequestService
        );
    }

    @Test
    void should_grant_the_connection_issue_a_code_and_complete_the_request_in_order() {
        OauthAuthorizationRequestDto request = buildRequest("state-1");
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setOauthConnectionId(CONNECTION_ID);
        when(oauthScopeService.parse("tasks:read")).thenReturn(scopes);
        when(oauthClientService.displayNameFor(CLIENT_ID)).thenReturn("Claude");
        when(oauthConnectionService.grant(ACCOUNT_ID, CLIENT_ID, "Claude", scopes)).thenReturn(connection);
        when(oauthAuthorizationCodeService.issue(request, ACCOUNT_ID, CONNECTION_ID)).thenReturn("code-id.secret");

        String redirectUrl = oauthConsentService.grant(request, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(oauthConnectionService, oauthAuthorizationCodeService, oauthAuthorizationRequestService);
        inOrder.verify(oauthConnectionService).grant(ACCOUNT_ID, CLIENT_ID, "Claude", scopes);
        inOrder.verify(oauthAuthorizationCodeService).issue(request, ACCOUNT_ID, CONNECTION_ID);
        inOrder.verify(oauthAuthorizationRequestService).complete(REQUEST_ID);
        inOrder.verifyNoMoreInteractions();
        UriComponents redirect = UriComponentsBuilder.fromUriString(redirectUrl).build();
        assertThat(redirect.getHost()).isEqualTo("claude.ai");
        assertThat(redirect.getQueryParams().getFirst("code")).isEqualTo("code-id.secret");
        assertThat(redirect.getQueryParams().getFirst("state")).isEqualTo("state-1");
    }

    @Test
    void should_omit_the_state_from_the_granted_redirect_when_the_client_sent_none() {
        OauthAuthorizationRequestDto request = buildRequest(null);
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setOauthConnectionId(CONNECTION_ID);
        when(oauthScopeService.parse("tasks:read")).thenReturn(scopes);
        when(oauthClientService.displayNameFor(CLIENT_ID)).thenReturn("Claude");
        when(oauthConnectionService.grant(ACCOUNT_ID, CLIENT_ID, "Claude", scopes)).thenReturn(connection);
        when(oauthAuthorizationCodeService.issue(request, ACCOUNT_ID, CONNECTION_ID)).thenReturn("code-id.secret");

        String redirectUrl = oauthConsentService.grant(request, ACCOUNT_ID);

        UriComponents redirect = UriComponentsBuilder.fromUriString(redirectUrl).build();
        assertThat(redirect.getQueryParams().containsKey("state")).isFalse();
    }

    @Test
    void should_deny_by_completing_the_request_and_redirecting_with_access_denied() {
        OauthAuthorizationRequestDto request = buildRequest("state-1");

        String redirectUrl = oauthConsentService.deny(request, ACCOUNT_ID);

        verify(oauthAuthorizationRequestService).complete(REQUEST_ID);
        UriComponents redirect = UriComponentsBuilder.fromUriString(redirectUrl).build();
        assertThat(redirect.getHost()).isEqualTo("claude.ai");
        assertThat(redirect.getQueryParams().getFirst("error")).isEqualTo("access_denied");
        assertThat(redirect.getQueryParams().getFirst("state")).isEqualTo("state-1");
        assertThat(redirect.getQueryParams().containsKey("code")).isFalse();
    }

    @Test
    void should_not_touch_connections_or_codes_when_denying() {
        OauthAuthorizationRequestDto request = buildRequest("state-1");

        oauthConsentService.deny(request, ACCOUNT_ID);

        verifyNoInteractions(oauthConnectionService);
        verifyNoInteractions(oauthAuthorizationCodeService);
        verify(oauthClientService, never()).displayNameFor(CLIENT_ID);
    }

    private OauthAuthorizationRequestDto buildRequest(String state) {
        OauthAuthorizationRequestDto request = new OauthAuthorizationRequestDto();
        request.setOauthAuthorizationRequestId(REQUEST_ID);
        request.setClientId(CLIENT_ID);
        request.setRedirectUri("https://claude.ai/cb");
        request.setScope("tasks:read");
        request.setState(state);
        return request;
    }
}
