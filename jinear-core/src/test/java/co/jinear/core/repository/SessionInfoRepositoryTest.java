package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/session_info_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/session_info_repository_revert.sql")
class SessionInfoRepositoryTest extends BaseJpaTest {

    private static final String ACCOUNT_ID = "jpa-si-account";
    private static final Date NOW = Timestamp.valueOf("2026-03-05 10:00:00");
    private static final Date OLDEST_CREATED_DATE = Timestamp.valueOf("2025-09-06 10:00:00");

    @Autowired
    private SessionInfoRepository sessionInfoRepository;

    @Test
    void should_list_only_active_browser_sessions_of_the_account_last_active_first() {
        List<SessionInfo> result = sessionInfoRepository.findAllActiveSessionsWithoutProvider(ACCOUNT_ID, ProviderType.OAUTH_CONNECTION, NOW, OLDEST_CREATED_DATE);

        assertThat(result)
                .extracting(SessionInfo::getSessionInfoId)
                .containsExactly("jpa-si-older-active-now", "jpa-si-never-active", "jpa-si-without-planned-end");
    }

    @Test
    void should_end_only_the_given_sessions_of_the_account_and_keep_an_earlier_end() {
        List<String> sessionInfoIds = List.of("jpa-si-never-active", "jpa-si-ended", "jpa-si-other-account");

        sessionInfoRepository.updateAsEnded(ACCOUNT_ID, sessionInfoIds, NOW, SessionEndReason.ENDED_BY_USER);

        SessionInfo ended = testEntityManager.find(SessionInfo.class, "jpa-si-never-active");
        assertThat(ended.getEndedAt()).isEqualTo(NOW);
        assertThat(ended.getEndReason()).isEqualTo(SessionEndReason.ENDED_BY_USER);
        assertThat(testEntityManager.find(SessionInfo.class, "jpa-si-ended").getEndReason()).isEqualTo(SessionEndReason.LOGOUT);
        assertThat(testEntityManager.find(SessionInfo.class, "jpa-si-other-account").getEndedAt()).isNull();
        assertThat(testEntityManager.find(SessionInfo.class, "jpa-si-older-active-now").getEndedAt()).isNull();
    }

    @Test
    void should_update_last_active_and_client_only_when_the_session_is_not_ended() {
        sessionInfoRepository.updateLastActiveOfNotEndedSession("jpa-si-never-active", NOW, "203.0.113.7", "Mozilla/5.0");
        sessionInfoRepository.updateLastActiveOfNotEndedSession("jpa-si-ended", NOW, "203.0.113.7", "Mozilla/5.0");

        SessionInfo active = testEntityManager.find(SessionInfo.class, "jpa-si-never-active");
        assertThat(active.getLastActiveAt()).isEqualTo(NOW);
        assertThat(active.getRemoteAddr()).isEqualTo("203.0.113.7");
        assertThat(active.getUserAgent()).isEqualTo("Mozilla/5.0");
        assertThat(testEntityManager.find(SessionInfo.class, "jpa-si-ended").getLastActiveAt()).isNull();
    }

    @Test
    void should_write_the_connection_and_client_name_of_a_session() {
        sessionInfoRepository.updateOauthConnection("jpa-si-connection", "jpa-connection", "Claude");

        SessionInfo sessionInfo = testEntityManager.find(SessionInfo.class, "jpa-si-connection");
        assertThat(sessionInfo.getOauthConnectionId()).isEqualTo("jpa-connection");
        assertThat(sessionInfo.getClientName()).isEqualTo("Claude");
    }
}
