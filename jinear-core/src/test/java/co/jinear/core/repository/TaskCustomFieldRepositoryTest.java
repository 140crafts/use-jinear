package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.repository.task.TaskCustomFieldRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_custom_field_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_custom_field_repository_revert.sql")
class TaskCustomFieldRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-cfr-workspace";
    private static final String TEAM_ID = "jpa-cfr-team";

    @Autowired
    private TaskCustomFieldRepository taskCustomFieldRepository;

    @Test
    void should_find_active_field_by_id_and_convert_its_type() {
        Optional<TaskCustomField> field = taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("jpa-cfr-team-priority");

        assertThat(field).isPresent();
        assertThat(field.get().getName()).isEqualTo("Priority");
        assertThat(field.get().getFieldType()).isEqualTo(TaskCustomFieldType.SELECT);
        assertThat(field.get().getTeamId()).isEqualTo(TEAM_ID);
    }

    @Test
    void should_not_find_deleted_field_by_id() {
        Optional<TaskCustomField> deleted = taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("jpa-cfr-ws-old");

        assertThat(deleted).isEmpty();
        assertThat(testEntityManager.find(TaskCustomField.class, "jpa-cfr-ws-old").getPassiveId()).isEqualTo("jpa-cfr-passive");
    }

    @Test
    void should_retrieve_workspace_fields_in_order_without_team_fields_and_deleted_fields() {
        List<TaskCustomField> fields = taskCustomFieldRepository.findAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID);

        assertThat(fields)
                .extracting(TaskCustomField::getTaskCustomFieldId)
                .containsExactly("jpa-cfr-ws-customer", "jpa-cfr-ws-estimate");
    }

    @Test
    void should_retrieve_team_own_fields_in_order_without_other_team_fields_and_deleted_fields() {
        List<TaskCustomField> fields = taskCustomFieldRepository.findAllByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, TEAM_ID);

        assertThat(fields)
                .extracting(TaskCustomField::getTaskCustomFieldId)
                .containsExactly("jpa-cfr-team-priority", "jpa-cfr-team-reviewers");
    }

    @Test
    void should_retrieve_last_active_workspace_field() {
        Optional<TaskCustomField> last = taskCustomFieldRepository.findFirstByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID);

        assertThat(last).map(TaskCustomField::getTaskCustomFieldId).contains("jpa-cfr-ws-estimate");
    }

    @Test
    void should_retrieve_last_active_team_field() {
        Optional<TaskCustomField> last = taskCustomFieldRepository.findFirstByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID, TEAM_ID);

        assertThat(last).map(TaskCustomField::getTaskCustomFieldId).contains("jpa-cfr-team-reviewers");
    }

    @Test
    void should_retrieve_no_last_field_for_scope_without_fields() {
        Optional<TaskCustomField> last = taskCustomFieldRepository.findFirstByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID, "jpa-cfr-team-empty");

        assertThat(last).isEmpty();
    }

    @Test
    void should_count_active_fields_of_workspace_and_team_scope() {
        long workspaceCount = taskCustomFieldRepository.countAllByWorkspaceIdAndTeamIdIsNullAndPassiveIdIsNull(WORKSPACE_ID);
        long projectCount = taskCustomFieldRepository.countAllByWorkspaceIdAndTeamIdAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID);

        assertThat(workspaceCount).isEqualTo(2L);
        assertThat(projectCount).isEqualTo(2L);
    }

    @Test
    void should_find_ids_with_name_ignoring_case_in_whole_workspace() {
        List<String> upperCase = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "CUSTOMER");
        List<String> teamFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "reviewers");
        List<String> otherTeamFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "other team field");

        assertThat(upperCase).containsExactly("jpa-cfr-ws-customer");
        assertThat(teamFieldName).containsExactly("jpa-cfr-team-reviewers");
        assertThat(otherTeamFieldName).containsExactly("jpa-cfr-other-team-field");
    }

    @Test
    void should_not_find_ids_of_deleted_fields_or_other_workspaces_by_name() {
        List<String> deletedName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "old");
        List<String> otherWorkspaceName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields("jpa-cfr-workspace-2", TEAM_ID, "customer");

        assertThat(deletedName).isEmpty();
        assertThat(otherWorkspaceName).containsExactly("jpa-cfr-other-ws-customer");
    }

    @Test
    void should_find_ids_with_name_in_workspace_fields_or_own_fields_of_team() {
        List<String> workspaceFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields(WORKSPACE_ID, TEAM_ID, "CUSTOMER");
        List<String> teamFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields(WORKSPACE_ID, TEAM_ID, "PRIORITY");
        List<String> otherTeamFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields(WORKSPACE_ID, TEAM_ID, "other team field");
        List<String> deletedTeamFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrTeamOwnFields(WORKSPACE_ID, TEAM_ID, "retired");

        assertThat(workspaceFieldName).containsExactly("jpa-cfr-ws-customer");
        assertThat(teamFieldName).containsExactly("jpa-cfr-team-priority");
        assertThat(otherTeamFieldName).isEmpty();
        assertThat(deletedTeamFieldName).isEmpty();
    }
}
