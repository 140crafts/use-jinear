package co.jinear.core.manager.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.oauth.OauthConnectionListingResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.oauth.provider.OauthRefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthConnectionManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String CONNECTION_ID = "connection-1";

    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private OauthRefreshTokenService oauthRefreshTokenService;
    @Mock
    private SessionInfoService sessionInfoService;

    private OauthConnectionManager oauthConnectionManager;

    @BeforeEach
    void setUp() {
        oauthConnectionManager = new OauthConnectionManager(
                oauthConnectionService,
                oauthRefreshTokenService,
                sessionInfoService
        );
    }

    @Test
    void should_list_the_connections_of_the_current_account() {
        OauthConnectionDto connection = new OauthConnectionDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(oauthConnectionService.listForAccount(ACCOUNT_ID)).thenReturn(List.of(connection));

        OauthConnectionListingResponse response = oauthConnectionManager.listMyConnections();

        assertThat(response.getOauthConnectionDtoList()).containsExactly(connection);
    }

    @Test
    void should_revoke_the_tokens_before_the_connection_of_the_owner() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setAccountId(ACCOUNT_ID);
        when(oauthConnectionService.retrieve(CONNECTION_ID)).thenReturn(connection);

        BaseResponse response = oauthConnectionManager.revokeConnection(CONNECTION_ID);

        InOrder inOrder = Mockito.inOrder(oauthConnectionService, sessionInfoService, oauthRefreshTokenService);
        inOrder.verify(oauthConnectionService).retrieve(CONNECTION_ID);
        inOrder.verify(sessionInfoService).validateOwnership(ACCOUNT_ID);
        inOrder.verify(oauthRefreshTokenService).revokeAllForConnection(CONNECTION_ID);
        inOrder.verify(oauthConnectionService).revoke(CONNECTION_ID);
        inOrder.verifyNoMoreInteractions();
        assertThat(response).isNotNull();
    }

    @Test
    void should_refuse_revoking_the_connection_of_another_account() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setAccountId("someone-else");
        when(oauthConnectionService.retrieve(CONNECTION_ID)).thenReturn(connection);
        doThrow(new NoAccessException()).when(sessionInfoService).validateOwnership("someone-else");

        assertThatThrownBy(() -> oauthConnectionManager.revokeConnection(CONNECTION_ID))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(oauthRefreshTokenService);
        Mockito.verify(oauthConnectionService, Mockito.never()).revoke(CONNECTION_ID);
    }

    @Test
    void should_refuse_revoking_an_unknown_connection() {
        when(oauthConnectionService.retrieve(CONNECTION_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> oauthConnectionManager.revokeConnection(CONNECTION_ID))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(sessionInfoService);
        verifyNoInteractions(oauthRefreshTokenService);
    }
}
