package co.jinear.core.config.liquibase;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;

import java.sql.Timestamp;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/session_info_changeset_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/session_info_changeset_revert.sql")
class FillSessionInfoColumnsChangeSetTest extends BaseJpaTest {

    private static final String CHANGELOG_PATH = "db/changelog/changes/changelog-v29.xml";
    private static final String CHANGESET_ID = "jin-678-fill-new-session_info-columns-of-existing-sessions";

    @BeforeEach
    void runChangeSetSql() throws Exception {
        List<String> statements = ChangeSetSqlReader.readStatements(CHANGELOG_PATH, CHANGESET_ID);
        statements.forEach(this::executeStatement);
    }

    @Test
    void should_plan_the_end_of_a_browser_session_180_days_after_its_start_and_keep_it_active() {
        SessionInfo sessionInfo = testEntityManager.find(SessionInfo.class, "jpa-session-browser");

        assertThat(sessionInfo.getExpiresAt()).isEqualTo(Timestamp.valueOf("2026-06-30 10:00:00"));
        assertThat(sessionInfo.getEndedAt()).isNull();
        assertThat(sessionInfo.getLastActiveAt()).isNull();
        assertThat(sessionInfo.getClientName()).isNull();
    }

    @Test
    void should_copy_connection_and_client_name_to_the_session_of_an_active_connection() {
        SessionInfo sessionInfo = testEntityManager.find(SessionInfo.class, "jpa-session-connection");

        assertThat(sessionInfo.getOauthConnectionId()).isEqualTo("jpa-connection-active");
        assertThat(sessionInfo.getClientName()).isEqualTo("Claude");
        assertThat(sessionInfo.getExpiresAt()).isNull();
        assertThat(sessionInfo.getEndedAt()).isNull();
    }

    @Test
    void should_end_the_session_of_a_revoked_connection_and_keep_its_client_name() {
        SessionInfo sessionInfo = testEntityManager.find(SessionInfo.class, "jpa-session-revoked");

        assertThat(sessionInfo.getClientName()).isEqualTo("ChatGPT");
        assertThat(sessionInfo.getEndedAt()).isNotNull();
        assertThat(sessionInfo.getEndReason()).isEqualTo(SessionEndReason.CONNECTION_REVOKED);
    }

    private void executeStatement(String statement) {
        testEntityManager.getEntityManager()
                .createNativeQuery(statement)
                .executeUpdate();
    }
}
