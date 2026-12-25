package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.mockito.Mockito.when;

class OauthConnectionRevokeServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private OauthRefreshTokenService oauthRefreshTokenService;

    private OauthConnectionRevokeService oauthConnectionRevokeService;

    @BeforeEach
    void setUp() {
        oauthConnectionRevokeService = new OauthConnectionRevokeService(
                oauthConnectionService,
                oauthRefreshTokenService
        );
    }

    @Test
    void should_revoke_the_refresh_tokens_and_then_the_connection_for_every_connection() {
        OauthConnectionDto first = buildConnection("connection-1");
        OauthConnectionDto second = buildConnection("connection-2");
        when(oauthConnectionService.listForAccount(ACCOUNT_ID)).thenReturn(List.of(first, second));

        oauthConnectionRevokeService.revokeAllConnectionsOfAccount(ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(oauthConnectionService, oauthRefreshTokenService);
        inOrder.verify(oauthRefreshTokenService).revokeAllForConnection("connection-1");
        inOrder.verify(oauthConnectionService).revoke("connection-1");
        inOrder.verify(oauthRefreshTokenService).revokeAllForConnection("connection-2");
        inOrder.verify(oauthConnectionService).revoke("connection-2");
        inOrder.verifyNoMoreInteractions();
    }

    private OauthConnectionDto buildConnection(String oauthConnectionId) {
        OauthConnectionDto oauthConnectionDto = new OauthConnectionDto();
        oauthConnectionDto.setOauthConnectionId(oauthConnectionId);
        return oauthConnectionDto;
    }
}
