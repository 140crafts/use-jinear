package co.jinear.core.config.liquibase;

import co.jinear.core.configuration.BaseJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/normalize_emails_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/normalize_emails_revert.sql")
class NormalizeEmailsChangeSetTest extends BaseJpaTest {

    private static final String CHANGELOG_PATH = "db/changelog/changes/changelog-v29.xml";
    private static final String CHANGESET_ID = "jin-627-normalize-emails";

    @BeforeEach
    void runChangeSetSql() throws Exception {
        List<String> statements = ChangeSetSqlReader.readStatements(CHANGELOG_PATH, CHANGESET_ID);
        statements.forEach(this::executeStatement);
    }

    @Test
    void should_rename_every_active_account_whose_email_differs_only_in_letter_case_and_spaces_oldest_first() {
        assertThat(retrieveEmail("jpa-dup-pair-older")).isEqualTo("pair@jinear.test+dup1");
        assertThat(retrieveEmail("jpa-dup-pair-newer")).isEqualTo("pair@jinear.test+dup2");
    }

    @Test
    void should_number_accounts_created_at_the_same_time_by_account_id() {
        assertThat(retrieveEmail("jpa-dup-triple-a")).isEqualTo("triple@jinear.test+dup1");
        assertThat(retrieveEmail("jpa-dup-triple-b")).isEqualTo("triple@jinear.test+dup2");
        assertThat(retrieveEmail("jpa-dup-triple-newest")).isEqualTo("triple@jinear.test+dup3");
    }

    @Test
    void should_normalize_email_of_active_account_whose_only_duplicates_are_ghost_or_passive() {
        assertThat(retrieveEmail("jpa-dup-single")).isEqualTo("single@jinear.test");
    }

    @Test
    void should_keep_emails_of_ghost_and_passive_accounts_as_they_are() {
        assertThat(retrieveEmail("jpa-dup-single-ghost")).isEqualTo("single@jinear.test");
        assertThat(retrieveEmail("jpa-dup-single-passive")).isEqualTo("SINGLE@jinear.test");
    }

    @Test
    void should_normalize_emails_of_workspace_invitations() {
        assertThat(retrieveInvitationEmail("jpa-dup-invitation-mixed")).isEqualTo("guest@jinear.test");
        assertThat(retrieveInvitationEmail("jpa-dup-invitation-lower")).isEqualTo("other@jinear.test");
    }

    @Test
    void should_keep_empty_emails_empty() {
        assertThat(retrieveEmail("jpa-dup-deleted-first")).isEmpty();
        assertThat(retrieveEmail("jpa-dup-deleted-second")).isEmpty();
        assertThat(retrieveEmail("jpa-dup-empty-first")).isEmpty();
        assertThat(retrieveEmail("jpa-dup-empty-second")).isEmpty();
    }

    private void executeStatement(String statement) {
        testEntityManager.getEntityManager()
                .createNativeQuery(statement)
                .executeUpdate();
    }

    private String retrieveInvitationEmail(String workspaceInvitationId) {
        return (String) testEntityManager.getEntityManager()
                .createNativeQuery("select email from workspace_invitation where workspace_invitation_id = :workspaceInvitationId")
                .setParameter("workspaceInvitationId", workspaceInvitationId)
                .getSingleResult();
    }

    private String retrieveEmail(String accountId) {
        return (String) testEntityManager.getEntityManager()
                .createNativeQuery("select email from account where account_id = :accountId")
                .setParameter("accountId", accountId)
                .getSingleResult();
    }
}
