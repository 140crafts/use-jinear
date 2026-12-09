package co.jinear.core.repository.oauth;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.oauth.OauthClient;
import co.jinear.core.model.entity.oauth.OauthConnection;
import co.jinear.core.model.enumtype.oauth.OauthClientRegistrationType;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OauthClientRepositoryTest extends BaseJpaTest {

    private static final Date CUTOFF = DateHelper.substractDays(DateHelper.now(), 7);

    @Autowired
    private OauthClientRepository oauthClientRepository;
    @Autowired
    private OauthConnectionRepository oauthConnectionRepository;

    @Test
    void should_delete_a_dynamic_client_that_never_connected_and_is_old_enough() {
        saveClient("jpa-spam-1", OauthClientRegistrationType.DCR, 30);

        int deleted = purge();

        Optional<OauthClient> found = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-spam-1");
        assertThat(deleted).isEqualTo(1);
        assertThat(found).isEmpty();
    }

    @Test
    void should_keep_a_recent_dynamic_client_so_an_abandoned_consent_can_be_retried() {
        saveClient("jpa-fresh-1", OauthClientRegistrationType.DCR, 1);

        int deleted = purge();

        Optional<OauthClient> found = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-fresh-1");
        assertThat(deleted).isZero();
        assertThat(found).isPresent();
    }

    @Test
    void should_keep_a_dynamic_client_that_ever_connected() {
        saveClient("jpa-used-1", OauthClientRegistrationType.DCR, 30);
        saveConnection("jpa-used-1", false);

        int deleted = purge();

        Optional<OauthClient> found = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-used-1");
        assertThat(deleted).isZero();
        assertThat(found).isPresent();
    }

    @Test
    void should_keep_a_dynamic_client_whose_only_connection_was_revoked() {
        saveClient("jpa-disconnected-1", OauthClientRegistrationType.DCR, 30);
        saveConnection("jpa-disconnected-1", true);

        int deleted = purge();

        Optional<OauthClient> found = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-disconnected-1");
        assertThat(deleted).isZero();
        assertThat(found).isPresent();
    }

    @Test
    void should_never_touch_cimd_or_static_clients() {
        saveClient("https://jpa.claude.test/client.json", OauthClientRegistrationType.CIMD, 30);
        saveClient("jpa-static-1", OauthClientRegistrationType.STATIC, 30);

        int deleted = purge();

        Optional<OauthClient> cimd = oauthClientRepository.findByClientIdAndPassiveIdIsNull("https://jpa.claude.test/client.json");
        Optional<OauthClient> registered = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-static-1");
        assertThat(deleted).isZero();
        assertThat(cimd).isPresent();
        assertThat(registered).isPresent();
    }

    @Test
    void should_delete_only_the_unused_ones_when_both_kinds_are_present() {
        saveClient("jpa-spam-1", OauthClientRegistrationType.DCR, 30);
        saveClient("jpa-spam-2", OauthClientRegistrationType.DCR, 30);
        saveClient("jpa-used-1", OauthClientRegistrationType.DCR, 30);
        saveConnection("jpa-used-1", false);

        int deleted = purge();

        Optional<OauthClient> used = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-used-1");
        assertThat(deleted).isEqualTo(2);
        assertThat(used).isPresent();
    }

    @Test
    void should_not_find_a_revoked_client_by_client_id() {
        OauthClient revoked = saveClient("jpa-revoked-1", OauthClientRegistrationType.DCR, 30);
        revoked.setPassiveId("jpa-passive");
        testEntityManager.persistAndFlush(revoked);
        testEntityManager.clear();

        Optional<OauthClient> found = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-revoked-1");

        assertThat(found).isEmpty();
    }

    @Test
    void should_not_find_an_unknown_client_id() {
        Optional<OauthClient> found = oauthClientRepository.findByClientIdAndPassiveIdIsNull("jpa-unknown");

        assertThat(found).isEmpty();
    }

    @Test
    void should_page_the_active_clients_newest_first_without_revoked_ones() {
        saveClient("jpa-oldest", OauthClientRegistrationType.DCR, 30);
        saveClient("jpa-newest", OauthClientRegistrationType.DCR, 1);
        saveClient("jpa-middle", OauthClientRegistrationType.DCR, 10);
        OauthClient revoked = saveClient("jpa-revoked", OauthClientRegistrationType.DCR, 0);
        revoked.setPassiveId("jpa-passive");
        testEntityManager.persistAndFlush(revoked);
        testEntityManager.clear();

        Page<OauthClient> page = oauthClientRepository.findAllByPassiveIdIsNullOrderByCreatedDateDesc(PageRequest.of(0, 2));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent())
                .extracting(OauthClient::getClientId)
                .containsExactly("jpa-newest", "jpa-middle");
    }

    private OauthClient saveClient(String clientId, OauthClientRegistrationType type, int ageInDays) {
        Date issuedAt = DateHelper.substractDays(DateHelper.now(), ageInDays);
        OauthClient client = new OauthClient();
        client.setClientId(clientId);
        client.setClientName(clientId);
        client.setRegistrationType(type);
        client.setClientIdIssuedAt(issuedAt);
        client.setCreatedDate(issuedAt);
        return oauthClientRepository.save(client);
    }

    private void saveConnection(String clientId, boolean revoked) {
        OauthConnection connection = new OauthConnection();
        connection.setAccountId("jpa-account-1");
        connection.setClientId(clientId);
        connection.setClientName(clientId);
        connection.setGrantedScopes("tasks:read");
        if (revoked) {
            connection.setPassiveId("jpa-passive");
        }
        oauthConnectionRepository.save(connection);
    }

    private int purge() {
        int deleted = oauthClientRepository.deleteUnusedRegisteredBefore(OauthClientRegistrationType.DCR, CUTOFF);
        testEntityManager.clear();
        return deleted;
    }
}
