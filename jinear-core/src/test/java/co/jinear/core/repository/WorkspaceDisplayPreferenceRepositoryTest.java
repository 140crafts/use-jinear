package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.workspace.WorkspaceDisplayPreference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_display_preference_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_display_preference_repository_revert.sql")
class WorkspaceDisplayPreferenceRepositoryTest extends BaseJpaTest {

    @Autowired
    private WorkspaceDisplayPreferenceRepository workspaceDisplayPreferenceRepository;

    @Test
    void should_find_active_preference_of_account() {
        Optional<WorkspaceDisplayPreference> preference = workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull("jpa-wdp-account-active");

        assertThat(preference).map(WorkspaceDisplayPreference::getWorkspaceDisplayPreferenceId).contains("jpa-wdp-active");
    }

    @Test
    void should_find_nothing_when_only_removed_preference_exists() {
        Optional<WorkspaceDisplayPreference> preference = workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull("jpa-wdp-account-removed");

        assertThat(preference).isEmpty();
    }

    @Test
    void should_find_only_current_preference_when_account_changed_preference() {
        Optional<WorkspaceDisplayPreference> preference = workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull("jpa-wdp-account-changed");

        assertThat(preference).map(WorkspaceDisplayPreference::getWorkspaceDisplayPreferenceId).contains("jpa-wdp-new");
    }
}
