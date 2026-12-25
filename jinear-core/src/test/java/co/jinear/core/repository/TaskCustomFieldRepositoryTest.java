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
    private static final String PROJECT_ID = "jpa-cfr-project";

    @Autowired
    private TaskCustomFieldRepository taskCustomFieldRepository;

    @Test
    void should_find_active_field_by_id_and_convert_its_type() {
        Optional<TaskCustomField> field = taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("jpa-cfr-project-priority");

        assertThat(field).isPresent();
        assertThat(field.get().getName()).isEqualTo("Priority");
        assertThat(field.get().getFieldType()).isEqualTo(TaskCustomFieldType.SELECT);
        assertThat(field.get().getProjectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    void should_not_find_deleted_field_by_id() {
        Optional<TaskCustomField> deleted = taskCustomFieldRepository.findByTaskCustomFieldIdAndPassiveIdIsNull("jpa-cfr-ws-old");

        assertThat(deleted).isEmpty();
        assertThat(testEntityManager.find(TaskCustomField.class, "jpa-cfr-ws-old").getPassiveId()).isEqualTo("jpa-cfr-passive");
    }

    @Test
    void should_retrieve_workspace_fields_in_order_without_project_fields_and_deleted_fields() {
        List<TaskCustomField> fields = taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID);

        assertThat(fields)
                .extracting(TaskCustomField::getTaskCustomFieldId)
                .containsExactly("jpa-cfr-ws-customer", "jpa-cfr-ws-estimate");
    }

    @Test
    void should_retrieve_project_own_fields_in_order_without_other_project_fields_and_deleted_fields() {
        List<TaskCustomField> fields = taskCustomFieldRepository.findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderAsc(WORKSPACE_ID, PROJECT_ID);

        assertThat(fields)
                .extracting(TaskCustomField::getTaskCustomFieldId)
                .containsExactly("jpa-cfr-project-priority", "jpa-cfr-project-reviewers");
    }

    @Test
    void should_retrieve_last_active_workspace_field() {
        Optional<TaskCustomField> last = taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID);

        assertThat(last).map(TaskCustomField::getTaskCustomFieldId).contains("jpa-cfr-ws-estimate");
    }

    @Test
    void should_retrieve_last_active_project_field() {
        Optional<TaskCustomField> last = taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID, PROJECT_ID);

        assertThat(last).map(TaskCustomField::getTaskCustomFieldId).contains("jpa-cfr-project-reviewers");
    }

    @Test
    void should_retrieve_no_last_field_for_scope_without_fields() {
        Optional<TaskCustomField> last = taskCustomFieldRepository.findFirstByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByOrderDesc(WORKSPACE_ID, "jpa-cfr-project-empty");

        assertThat(last).isEmpty();
    }

    @Test
    void should_count_active_fields_of_workspace_and_project_scope() {
        long workspaceCount = taskCustomFieldRepository.countAllByWorkspaceIdAndProjectIdIsNullAndPassiveIdIsNull(WORKSPACE_ID);
        long projectCount = taskCustomFieldRepository.countAllByWorkspaceIdAndProjectIdAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID);

        assertThat(workspaceCount).isEqualTo(2L);
        assertThat(projectCount).isEqualTo(2L);
    }

    @Test
    void should_find_ids_with_name_ignoring_case_in_whole_workspace() {
        List<String> upperCase = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "CUSTOMER");
        List<String> projectFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "reviewers");
        List<String> otherProjectFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "other project field");

        assertThat(upperCase).containsExactly("jpa-cfr-ws-customer");
        assertThat(projectFieldName).containsExactly("jpa-cfr-project-reviewers");
        assertThat(otherProjectFieldName).containsExactly("jpa-cfr-other-project-field");
    }

    @Test
    void should_not_find_ids_of_deleted_fields_or_other_workspaces_by_name() {
        List<String> deletedName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWholeWorkspace(WORKSPACE_ID, "old");
        List<String> otherWorkspaceName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields("jpa-cfr-workspace-2", PROJECT_ID, "customer");

        assertThat(deletedName).isEmpty();
        assertThat(otherWorkspaceName).containsExactly("jpa-cfr-other-ws-customer");
    }

    @Test
    void should_find_ids_with_name_in_workspace_fields_or_own_fields_of_project() {
        List<String> workspaceFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(WORKSPACE_ID, PROJECT_ID, "CUSTOMER");
        List<String> projectFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(WORKSPACE_ID, PROJECT_ID, "PRIORITY");
        List<String> otherProjectFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(WORKSPACE_ID, PROJECT_ID, "other project field");
        List<String> deletedProjectFieldName = taskCustomFieldRepository.findAllActiveIdsWithNameIgnoringCaseInWorkspaceFieldsOrProjectOwnFields(WORKSPACE_ID, PROJECT_ID, "retired");

        assertThat(workspaceFieldName).containsExactly("jpa-cfr-ws-customer");
        assertThat(projectFieldName).containsExactly("jpa-cfr-project-priority");
        assertThat(otherProjectFieldName).isEmpty();
        assertThat(deletedProjectFieldName).isEmpty();
    }
}
