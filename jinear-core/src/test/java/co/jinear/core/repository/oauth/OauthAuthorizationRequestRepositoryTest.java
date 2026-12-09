package co.jinear.core.repository.oauth;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.oauth.OauthAuthorizationRequest;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OauthAuthorizationRequestRepositoryTest extends BaseJpaTest {

    @Autowired
    private OauthAuthorizationRequestRepository oauthAuthorizationRequestRepository;

    @Test
    void should_find_an_active_request_by_id() {
        OauthAuthorizationRequest saved = saveRequest(1, false);

        Optional<OauthAuthorizationRequest> found = oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(saved.getOauthAuthorizationRequestId());

        assertThat(found).isPresent();
    }

    @Test
    void should_not_find_an_answered_request_by_id() {
        OauthAuthorizationRequest saved = saveRequest(1, true);

        Optional<OauthAuthorizationRequest> found = oauthAuthorizationRequestRepository.findByOauthAuthorizationRequestIdAndPassiveIdIsNull(saved.getOauthAuthorizationRequestId());

        assertThat(found).isEmpty();
    }

    @Test
    void should_delete_only_the_requests_that_expired_before_the_cutoff() {
        OauthAuthorizationRequest expired = saveRequest(-2, false);
        OauthAuthorizationRequest live = saveRequest(2, false);
        Date cutoff = DateHelper.now();

        int deleted = oauthAuthorizationRequestRepository.deleteAllExpiredBefore(cutoff);
        testEntityManager.clear();

        assertThat(deleted).isEqualTo(1);
        assertThat(testEntityManager.find(OauthAuthorizationRequest.class, expired.getOauthAuthorizationRequestId())).isNull();
        assertThat(testEntityManager.find(OauthAuthorizationRequest.class, live.getOauthAuthorizationRequestId())).isNotNull();
    }

    @Test
    void should_delete_nothing_when_no_request_expired() {
        saveRequest(2, false);
        Date cutoff = DateHelper.now();

        int deleted = oauthAuthorizationRequestRepository.deleteAllExpiredBefore(cutoff);

        assertThat(deleted).isZero();
    }

    private OauthAuthorizationRequest saveRequest(int expiresInDays, boolean answered) {
        OauthAuthorizationRequest request = new OauthAuthorizationRequest();
        request.setClientId("jpa-client-1");
        request.setRedirectUri("https://jpa.claude.test/cb");
        request.setScope("tasks:read");
        request.setCodeChallenge("jpa-challenge");
        request.setCodeChallengeMethod("S256");
        request.setExpiresAt(DateHelper.addDays(DateHelper.now(), expiresInDays));
        if (answered) {
            request.setPassiveId("jpa-passive");
        }
        return testEntityManager.persistAndFlush(request);
    }
}
