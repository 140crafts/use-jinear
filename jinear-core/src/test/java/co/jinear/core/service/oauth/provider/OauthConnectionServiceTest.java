package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.entity.oauth.OauthConnection;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.repository.oauth.OauthConnectionRepository;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.session.SessionInfoUpdateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthConnectionServiceTest extends BaseTest {

    private static final String CONNECTION_ID = "connection-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String CLIENT_ID = "client-1";
    private static final String SESSION_INFO_ID = "session-1";

    @Mock
    private OauthConnectionRepository oauthConnectionRepository;
    @Mock
    private OauthScopeService oauthScopeService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private SessionInfoUpdateService sessionInfoUpdateService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private OauthDtoConverter oauthDtoConverter;

    private OauthConnectionService oauthConnectionService;

    @BeforeEach
    void setUp() {
        oauthConnectionService = new OauthConnectionService(
                oauthConnectionRepository,
                oauthScopeService,
                sessionInfoService,
                sessionInfoUpdateService,
                passiveService,
                oauthDtoConverter
        );
    }

    @Test
    void should_create_a_connection_with_a_session_on_the_first_grant() {
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read"));
        OauthConnectionDto connectionDto = new OauthConnectionDto();
        when(oauthConnectionRepository.findFirstByAccountIdAndClientIdAndPassiveIdIsNull(ACCOUNT_ID, CLIENT_ID)).thenReturn(Optional.empty());
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read");
        when(sessionInfoService.initialize(ProviderType.OAUTH_CONNECTION, ACCOUNT_ID)).thenReturn(SESSION_INFO_ID);
        when(oauthConnectionRepository.save(any(OauthConnection.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(oauthDtoConverter.convert(any(OauthConnection.class), isNull())).thenReturn(connectionDto);

        OauthConnectionDto granted = oauthConnectionService.grant(ACCOUNT_ID, CLIENT_ID, "Claude", scopes);

        assertThat(granted).isSameAs(connectionDto);
        ArgumentCaptor<OauthConnection> captor = ArgumentCaptor.forClass(OauthConnection.class);
        verify(oauthConnectionRepository).save(captor.capture());
        OauthConnection saved = captor.getValue();
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(saved.getClientName()).isEqualTo("Claude");
        assertThat(saved.getGrantedScopes()).isEqualTo("tasks:read");
        assertThat(saved.getSessionInfoId()).isEqualTo(SESSION_INFO_ID);
    }

    @Test
    void should_reuse_the_existing_connection_and_its_session_on_a_later_grant() {
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read", "notes:read"));
        OauthConnection existing = buildConnection();
        existing.setSessionInfoId(SESSION_INFO_ID);
        existing.setGrantedScopes("tasks:read");
        when(oauthConnectionRepository.findFirstByAccountIdAndClientIdAndPassiveIdIsNull(ACCOUNT_ID, CLIENT_ID)).thenReturn(Optional.of(existing));
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read notes:read");
        when(oauthConnectionRepository.save(existing)).thenReturn(existing);

        oauthConnectionService.grant(ACCOUNT_ID, CLIENT_ID, "Claude renamed", scopes);

        assertThat(existing.getGrantedScopes()).isEqualTo("tasks:read notes:read");
        assertThat(existing.getClientName()).isEqualTo("Claude renamed");
        assertThat(existing.getSessionInfoId()).isEqualTo(SESSION_INFO_ID);
        verify(sessionInfoService, never()).initialize(any(ProviderType.class), any(String.class));
        verify(sessionInfoUpdateService).updateOauthConnection(SESSION_INFO_ID, CONNECTION_ID, "Claude renamed");
    }

    @Test
    void should_retrieve_a_live_connection() {
        OauthConnection stored = buildConnection();
        OauthConnectionDto connectionDto = new OauthConnectionDto();
        when(oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(Optional.of(stored));
        when(oauthDtoConverter.convert(stored, null)).thenReturn(connectionDto);

        OauthConnectionDto retrieved = oauthConnectionService.retrieve(CONNECTION_ID);

        assertThat(retrieved).isSameAs(connectionDto);
    }

    @Test
    void should_refuse_retrieving_a_revoked_or_unknown_connection() {
        when(oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthConnectionService.retrieve(CONNECTION_ID))
                .isInstanceOf(NotFoundException.class);
        assertThat(oauthConnectionService.retrieveOptional(CONNECTION_ID)).isEmpty();
    }

    @Test
    void should_list_the_live_connections_of_an_account() {
        OauthConnection first = buildConnection();
        OauthConnection second = buildConnection();
        OauthConnectionDto firstDto = new OauthConnectionDto();
        OauthConnectionDto secondDto = new OauthConnectionDto();
        when(oauthConnectionRepository.findAllByAccountIdAndPassiveIdIsNullOrderByCreatedDateDesc(ACCOUNT_ID)).thenReturn(List.of(first, second));
        when(oauthDtoConverter.convert(first, null)).thenReturn(firstDto);
        when(oauthDtoConverter.convert(second, null)).thenReturn(secondDto);

        List<OauthConnectionDto> connections = oauthConnectionService.listForAccount(ACCOUNT_ID);

        assertThat(connections).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_retrieve_the_ids_of_the_active_connections_of_a_client() {
        OauthConnection first = buildConnection();
        OauthConnection second = buildConnection();
        second.setOauthConnectionId("connection-2");
        when(oauthConnectionRepository.findAllByClientIdAndPassiveIdIsNull(CLIENT_ID)).thenReturn(List.of(first, second));

        List<String> connectionIds = oauthConnectionService.retrieveActiveConnectionIdsOfClient(CLIENT_ID);

        assertThat(connectionIds).containsExactly(CONNECTION_ID, "connection-2");
    }

    @Test
    void should_count_the_active_connections() {
        when(oauthConnectionRepository.countByPassiveIdIsNull()).thenReturn(7L);

        long count = oauthConnectionService.countActive();

        assertThat(count).isEqualTo(7L);
    }

    @Test
    void should_touch_a_connection_by_stamping_its_last_use() {
        OauthConnection stored = buildConnection();
        when(oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(Optional.of(stored));

        oauthConnectionService.touch(CONNECTION_ID);

        assertThat(stored.getLastUsedAt()).isNotNull();
        verify(oauthConnectionRepository).save(stored);
    }

    @Test
    void should_refuse_touching_an_unknown_connection() {
        when(oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthConnectionService.touch(CONNECTION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_revoke_a_connection_with_a_passive_record_of_its_owner() {
        OauthConnection stored = buildConnection();
        stored.setSessionInfoId(SESSION_INFO_ID);
        when(oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(Optional.of(stored));
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn("passive-1");

        String passiveId = oauthConnectionService.revoke(CONNECTION_ID);

        assertThat(passiveId).isEqualTo("passive-1");
        assertThat(stored.getPassiveId()).isEqualTo("passive-1");
        verify(oauthConnectionRepository).save(stored);
        verify(sessionInfoUpdateService).endSessions(ACCOUNT_ID, List.of(SESSION_INFO_ID), SessionEndReason.CONNECTION_REVOKED);
    }

    @Test
    void should_refuse_revoking_an_unknown_connection() {
        when(oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthConnectionService.revoke(CONNECTION_ID))
                .isInstanceOf(NotFoundException.class);
        verify(oauthConnectionRepository, never()).save(any(OauthConnection.class));
    }

    private OauthConnection buildConnection() {
        OauthConnection connection = new OauthConnection();
        connection.setOauthConnectionId(CONNECTION_ID);
        connection.setAccountId(ACCOUNT_ID);
        connection.setClientId(CLIENT_ID);
        return connection;
    }
}
