package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.token.Token;
import co.jinear.core.model.enumtype.token.TokenType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/auth_token_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/auth_token_repository_revert.sql")
class TokenRepositoryTest extends BaseJpaTest {

    private static final Long NOW = 1_800_000_000_000L;
    private static final Long FAR_FUTURE = 4_102_444_800_000L;
    private static final Long PENALTY = 60_000L;

    @Autowired
    private TokenRepository tokenRepository;

    @Test
    void should_retrieve_newest_valid_token_of_related_object_and_type() {
        Optional<Token> token = tokenRepository.findFirstByRelatedObjectAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-related", TokenType.EMAIL_LOGIN, NOW);

        assertThat(token).map(Token::getTokenId).contains("jpa-auth-token-new");
    }

    @Test
    void should_not_retrieve_token_when_all_tokens_of_related_object_are_expired() {
        Optional<Token> token = tokenRepository.findFirstByRelatedObjectAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-related", TokenType.EMAIL_LOGIN, FAR_FUTURE);

        assertThat(token).isEmpty();
    }

    @Test
    void should_find_valid_token_by_unique_token_and_type() {
        Optional<Token> token = tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull("jpa-unique-old", TokenType.EMAIL_LOGIN, NOW);

        assertThat(token).map(Token::getTokenId).contains("jpa-auth-token-old");
    }

    @Test
    void should_not_find_expired_passive_or_other_type_token_by_unique_token() {
        Optional<Token> expired = tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull("jpa-unique-expired", TokenType.EMAIL_LOGIN, NOW);
        Optional<Token> passive = tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull("jpa-unique-passive", TokenType.EMAIL_LOGIN, NOW);
        Optional<Token> otherType = tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull("jpa-unique-other-type", TokenType.EMAIL_LOGIN, NOW);

        assertThat(expired).isEmpty();
        assertThat(passive).isEmpty();
        assertThat(otherType).isEmpty();
    }

    @Test
    void should_charge_attempt_by_shortening_expiry_of_valid_token() {
        int updated = tokenRepository.chargeAttempt("jpa-auth-token-old", PENALTY, NOW);

        assertThat(updated).isEqualTo(1);
        assertThat(testEntityManager.find(Token.class, "jpa-auth-token-old").getExpiresAt()).isEqualTo(FAR_FUTURE - PENALTY);
        assertThat(testEntityManager.find(Token.class, "jpa-auth-token-new").getExpiresAt()).isEqualTo(FAR_FUTURE);
    }

    @Test
    void should_not_charge_attempt_on_expired_or_passive_token() {
        int expiredUpdated = tokenRepository.chargeAttempt("jpa-auth-token-expired", PENALTY, NOW);
        int passiveUpdated = tokenRepository.chargeAttempt("jpa-auth-token-passive", PENALTY, NOW);

        assertThat(expiredUpdated).isZero();
        assertThat(passiveUpdated).isZero();
        assertThat(testEntityManager.find(Token.class, "jpa-auth-token-expired").getExpiresAt()).isEqualTo(1_700_000_000_000L);
        assertThat(testEntityManager.find(Token.class, "jpa-auth-token-passive").getExpiresAt()).isEqualTo(FAR_FUTURE);
    }

    @Test
    void should_expire_token_when_charged_penalty_passes_now() {
        int firstCharge = tokenRepository.chargeAttempt("jpa-auth-token-almost", PENALTY, NOW);
        int secondCharge = tokenRepository.chargeAttempt("jpa-auth-token-almost", PENALTY, NOW);
        Optional<Token> token = tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull("jpa-unique-almost", TokenType.EMAIL_LOGIN, NOW);

        assertThat(firstCharge).isEqualTo(1);
        assertThat(secondCharge).isZero();
        assertThat(token).isEmpty();
    }
}
