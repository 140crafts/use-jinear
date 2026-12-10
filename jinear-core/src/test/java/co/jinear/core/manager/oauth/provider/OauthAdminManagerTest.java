package co.jinear.core.manager.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthClientDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.oauth.OauthClientListingResponse;
import co.jinear.core.service.oauth.provider.OauthClientService;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.oauth.provider.OauthRefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthAdminManagerTest extends BaseTest {

    private static final String CLIENT_ID = "client-1";
    private static final String FIRST_CONNECTION_ID = "connection-1";
    private static final String SECOND_CONNECTION_ID = "connection-2";

    @Mock
    private OauthClientService oauthClientService;
    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private OauthRefreshTokenService oauthRefreshTokenService;

    private OauthAdminManager oauthAdminManager;

    @BeforeEach
    void setUp() {
        oauthAdminManager = new OauthAdminManager(oauthClientService, oauthConnectionService, oauthRefreshTokenService);
    }

    @Test
    void should_list_clients_with_a_page_size_of_one_hundred() {
        OauthClientDto client = new OauthClientDto();
        Page<OauthClientDto> clients = new PageImpl<>(List.of(client));
        when(oauthClientService.listClients(any(Pageable.class))).thenReturn(clients);

        OauthClientListingResponse response = oauthAdminManager.listClients(2);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(oauthClientService).listClients(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(response.getOauthClientDtoPage().getContent()).containsExactly(client);
        assertThat(response.getOauthClientDtoPage().getTotalElements()).isEqualTo(1);
    }

    @Test
    void should_revoke_a_client() {
        when(oauthConnectionService.retrieveActiveConnectionIdsOfClient(CLIENT_ID)).thenReturn(List.of());

        BaseResponse response = oauthAdminManager.revokeClient(CLIENT_ID);

        verify(oauthClientService).revokeClient(CLIENT_ID);
        verifyNoInteractions(oauthRefreshTokenService);
        assertThat(response).isNotNull();
    }

    @Test
    void should_revoke_refresh_tokens_and_connections_of_a_revoked_client() {
        when(oauthConnectionService.retrieveActiveConnectionIdsOfClient(CLIENT_ID)).thenReturn(List.of(FIRST_CONNECTION_ID, SECOND_CONNECTION_ID));

        oauthAdminManager.revokeClient(CLIENT_ID);

        InOrder inOrder = Mockito.inOrder(oauthClientService, oauthRefreshTokenService, oauthConnectionService);
        inOrder.verify(oauthClientService).revokeClient(CLIENT_ID);
        inOrder.verify(oauthRefreshTokenService).revokeAllForConnection(FIRST_CONNECTION_ID);
        inOrder.verify(oauthConnectionService).revoke(FIRST_CONNECTION_ID);
        inOrder.verify(oauthRefreshTokenService).revokeAllForConnection(SECOND_CONNECTION_ID);
        inOrder.verify(oauthConnectionService).revoke(SECOND_CONNECTION_ID);
    }

    @Test
    void should_not_swallow_the_refusal_of_an_unknown_client() {
        doThrow(new BusinessException("oauth.error.invalid-client")).when(oauthClientService).revokeClient(CLIENT_ID);

        assertThatThrownBy(() -> oauthAdminManager.revokeClient(CLIENT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.invalid-client");

        verifyNoInteractions(oauthConnectionService, oauthRefreshTokenService);
    }
}
