package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.repository.task.TaskCustomFieldValueRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_custom_field_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_custom_field_repository_revert.sql")
class TaskCustomFieldValueRepositoryTest extends BaseJpaTest {

    @Autowired
    private TaskCustomFieldValueRepository taskCustomFieldValueRepository;

    @Test
    void should_passivize_active_values_of_one_task_field_only() {
        taskCustomFieldValueRepository.passivizeActiveValuesOfTaskField("jpa-cfr-task", "jpa-cfr-project-priority", "jpa-cfr-new-passive");

        assertThat(passiveIdOf("jpa-cfr-value-low")).isEqualTo("jpa-cfr-new-passive");
        assertThat(passiveIdOf("jpa-cfr-value-high-old")).isEqualTo("jpa-cfr-passive");
        assertThat(passiveIdOf("jpa-cfr-value-customer")).isNull();
        assertThat(passiveIdOf("jpa-cfr-value-priority-2")).isNull();
    }

    @Test
    void should_passivize_nothing_when_task_has_no_value_of_field() {
        taskCustomFieldValueRepository.passivizeActiveValuesOfTaskField("jpa-cfr-task", "jpa-cfr-project-reviewers", "jpa-cfr-new-passive");

        assertThat(passiveIdOf("jpa-cfr-value-low")).isNull();
        assertThat(passiveIdOf("jpa-cfr-value-customer")).isNull();
    }

    @Test
    void should_passivize_active_values_of_field_on_all_tasks_and_keep_other_fields() {
        taskCustomFieldValueRepository.passivizeActiveValuesOfFieldOnAllTasks("jpa-cfr-ws-customer", "jpa-cfr-new-passive");

        assertThat(passiveIdOf("jpa-cfr-value-customer")).isEqualTo("jpa-cfr-new-passive");
        assertThat(passiveIdOf("jpa-cfr-value-customer-2")).isEqualTo("jpa-cfr-new-passive");
        assertThat(passiveIdOf("jpa-cfr-value-low")).isNull();
        assertThat(passiveIdOf("jpa-cfr-value-priority-2")).isNull();
    }

    @Test
    void should_keep_old_passive_id_when_field_is_passivized_on_all_tasks() {
        taskCustomFieldValueRepository.passivizeActiveValuesOfFieldOnAllTasks("jpa-cfr-project-priority", "jpa-cfr-new-passive");

        assertThat(passiveIdOf("jpa-cfr-value-high-old")).isEqualTo("jpa-cfr-passive");
        assertThat(passiveIdOf("jpa-cfr-value-low")).isEqualTo("jpa-cfr-new-passive");
    }

    private String passiveIdOf(String valueId) {
        return testEntityManager.find(TaskCustomFieldValue.class, valueId).getPassiveId();
    }
}
