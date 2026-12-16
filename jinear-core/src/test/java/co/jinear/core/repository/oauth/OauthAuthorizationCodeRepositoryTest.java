package co.jinear.core.repository.oauth;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.oauth.OauthAuthorizationCode;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OauthAuthorizationCodeRepositoryTest extends BaseJpaTest {

    @Autowired
    private OauthAuthorizationCodeRepository oauthAuthorizationCodeRepository;

    @Test
    void should_find_an_active_code_by_id() {
        OauthAuthorizationCode saved = saveCode(1, false);

        Optional<OauthAuthorizationCode> found = oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(saved.getOauthAuthorizationCodeId());

        assertThat(found).isPresent();
    }

    @Test
    void should_not_find_a_spent_code_by_id() {
        OauthAuthorizationCode saved = saveCode(1, true);

        Optional<OauthAuthorizationCode> found = oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(saved.getOauthAuthorizationCodeId());

        assertThat(found).isEmpty();
    }

    @Test
    void should_delete_only_the_codes_that_expired_before_the_cutoff() {
        OauthAuthorizationCode expired = saveCode(-2, false);
        OauthAuthorizationCode live = saveCode(2, false);
        Date cutoff = DateHelper.now();

        int deleted = oauthAuthorizationCodeRepository.deleteAllExpiredBefore(cutoff);
        testEntityManager.clear();

        assertThat(deleted).isEqualTo(1);
        assertThat(testEntityManager.find(OauthAuthorizationCode.class, expired.getOauthAuthorizationCodeId())).isNull();
        assertThat(testEntityManager.find(OauthAuthorizationCode.class, live.getOauthAuthorizationCodeId())).isNotNull();
    }

    @Test
    void should_delete_nothing_when_no_code_expired() {
        saveCode(2, false);
        Date cutoff = DateHelper.now();

        int deleted = oauthAuthorizationCodeRepository.deleteAllExpiredBefore(cutoff);

        assertThat(deleted).isZero();
    }

    private OauthAuthorizationCode saveCode(int expiresInDays, boolean spent) {
        OauthAuthorizationCode code = new OauthAuthorizationCode();
        code.setHashedCode("jpa-hash");
        code.setAccountId("jpa-account-1");
        code.setClientId("jpa-client-1");
        code.setOauthConnectionId("jpa-connection-1");
        code.setRedirectUri("https://jpa.claude.test/cb");
        code.setExpiresAt(DateHelper.addDays(DateHelper.now(), expiresInDays));
        if (spent) {
            code.setPassiveId("jpa-passive");
        }
        return testEntityManager.persistAndFlush(code);
    }
}
