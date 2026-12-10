package co.jinear.core.repository.oauth;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.oauth.OauthConnection;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OauthConnectionRepositoryTest extends BaseJpaTest {

    private static final String ACCOUNT_ID = "jpa-account-1";

    @Autowired
    private OauthConnectionRepository oauthConnectionRepository;

    @Test
    void should_find_an_active_connection_by_id() {
        OauthConnection saved = saveConnection(ACCOUNT_ID, "jpa-client-a", 1, false);

        Optional<OauthConnection> found = oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(saved.getOauthConnectionId());

        assertThat(found).isPresent();
    }

    @Test
    void should_not_find_a_revoked_connection_by_id() {
        OauthConnection saved = saveConnection(ACCOUNT_ID, "jpa-client-a", 1, true);

        Optional<OauthConnection> found = oauthConnectionRepository.findByOauthConnectionIdAndPassiveIdIsNull(saved.getOauthConnectionId());

        assertThat(found).isEmpty();
    }

    @Test
    void should_list_the_connections_of_an_account_newest_first_without_revoked_ones() {
        saveConnection(ACCOUNT_ID, "jpa-client-old", 10, false);
        saveConnection(ACCOUNT_ID, "jpa-client-new", 1, false);
        saveConnection(ACCOUNT_ID, "jpa-client-revoked", 0, true);
        saveConnection("jpa-account-2", "jpa-client-other", 0, false);

        List<OauthConnection> connections = oauthConnectionRepository.findAllByAccountIdAndPassiveIdIsNullOrderByCreatedDateDesc(ACCOUNT_ID);

        assertThat(connections)
                .extracting(OauthConnection::getClientId)
                .containsExactly("jpa-client-new", "jpa-client-old");
    }

    @Test
    void should_list_nothing_for_an_account_without_connections() {
        List<OauthConnection> connections = oauthConnectionRepository.findAllByAccountIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-nobody");

        assertThat(connections).isEmpty();
    }

    @Test
    void should_find_the_active_connection_of_an_account_and_client() {
        saveConnection(ACCOUNT_ID, "jpa-client-a", 1, false);
        saveConnection("jpa-account-2", "jpa-client-a", 1, false);

        Optional<OauthConnection> found = oauthConnectionRepository.findFirstByAccountIdAndClientIdAndPassiveIdIsNull(ACCOUNT_ID, "jpa-client-a");

        assertThat(found).isPresent();
        assertThat(found.get().getAccountId()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_not_find_a_revoked_connection_of_an_account_and_client() {
        saveConnection(ACCOUNT_ID, "jpa-client-a", 1, true);

        Optional<OauthConnection> found = oauthConnectionRepository.findFirstByAccountIdAndClientIdAndPassiveIdIsNull(ACCOUNT_ID, "jpa-client-a");

        assertThat(found).isEmpty();
    }

    @Test
    void should_list_the_active_connections_of_a_client_across_accounts() {
        OauthConnection first = saveConnection(ACCOUNT_ID, "jpa-client-a", 1, false);
        OauthConnection second = saveConnection("jpa-account-2", "jpa-client-a", 2, false);
        saveConnection("jpa-account-3", "jpa-client-a", 1, true);
        saveConnection(ACCOUNT_ID, "jpa-client-b", 1, false);

        List<OauthConnection> connections = oauthConnectionRepository.findAllByClientIdAndPassiveIdIsNull("jpa-client-a");

        assertThat(connections)
                .extracting(OauthConnection::getOauthConnectionId)
                .containsExactlyInAnyOrder(first.getOauthConnectionId(), second.getOauthConnectionId());
    }

    @Test
    void should_count_only_the_active_connections() {
        saveConnection(ACCOUNT_ID, "jpa-client-a", 1, false);
        saveConnection("jpa-account-2", "jpa-client-b", 1, false);
        saveConnection(ACCOUNT_ID, "jpa-client-c", 1, true);

        long count = oauthConnectionRepository.countByPassiveIdIsNull();

        assertThat(count).isEqualTo(2);
    }

    private OauthConnection saveConnection(String accountId, String clientId, int ageInDays, boolean revoked) {
        Date createdDate = DateHelper.substractDays(DateHelper.now(), ageInDays);
        OauthConnection connection = new OauthConnection();
        connection.setAccountId(accountId);
        connection.setClientId(clientId);
        connection.setClientName(clientId);
        connection.setGrantedScopes("tasks:read");
        connection.setCreatedDate(createdDate);
        if (revoked) {
            connection.setPassiveId("jpa-passive");
        }
        return testEntityManager.persistAndFlush(connection);
    }
}
