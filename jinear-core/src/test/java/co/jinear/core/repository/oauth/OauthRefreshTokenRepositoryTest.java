package co.jinear.core.repository.oauth;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.oauth.OauthRefreshToken;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OauthRefreshTokenRepositoryTest extends BaseJpaTest {

    @Autowired
    private OauthRefreshTokenRepository oauthRefreshTokenRepository;

    @Test
    void should_find_an_active_token_by_id() {
        OauthRefreshToken saved = saveToken("jpa-connection-1", false);

        Optional<OauthRefreshToken> found = oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(saved.getOauthRefreshTokenId());

        assertThat(found).isPresent();
        assertThat(found.get().getHashedToken()).isEqualTo("jpa-hash");
    }

    @Test
    void should_not_find_a_revoked_token_by_id() {
        OauthRefreshToken saved = saveToken("jpa-connection-1", true);

        Optional<OauthRefreshToken> found = oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(saved.getOauthRefreshTokenId());

        assertThat(found).isEmpty();
    }

    @Test
    void should_list_only_the_active_tokens_of_a_connection() {
        OauthRefreshToken active = saveToken("jpa-connection-1", false);
        saveToken("jpa-connection-1", true);
        saveToken("jpa-connection-2", false);

        List<OauthRefreshToken> tokens = oauthRefreshTokenRepository.findAllByOauthConnectionIdAndPassiveIdIsNull("jpa-connection-1");

        assertThat(tokens)
                .extracting(OauthRefreshToken::getOauthRefreshTokenId)
                .containsExactly(active.getOauthRefreshTokenId());
    }

    @Test
    void should_list_nothing_for_an_unknown_connection() {
        List<OauthRefreshToken> tokens = oauthRefreshTokenRepository.findAllByOauthConnectionIdAndPassiveIdIsNull("jpa-unknown");

        assertThat(tokens).isEmpty();
    }

    private OauthRefreshToken saveToken(String connectionId, boolean revoked) {
        OauthRefreshToken token = new OauthRefreshToken();
        token.setHashedToken("jpa-hash");
        token.setOauthConnectionId(connectionId);
        token.setExpiresAt(DateHelper.addDays(DateHelper.now(), 30));
        if (revoked) {
            token.setPassiveId("jpa-passive");
        }
        return testEntityManager.persistAndFlush(token);
    }
}
