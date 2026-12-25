package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import co.jinear.core.repository.task.TaskCustomFieldOptionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_custom_field_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_custom_field_repository_revert.sql")
class TaskCustomFieldOptionRepositoryTest extends BaseJpaTest {

    private static final String FIELD_ID = "jpa-cfr-project-priority";

    @Autowired
    private TaskCustomFieldOptionRepository taskCustomFieldOptionRepository;

    @Test
    void should_find_active_option_by_id() {
        Optional<TaskCustomFieldOption> option = taskCustomFieldOptionRepository.findByTaskCustomFieldOptionIdAndPassiveIdIsNull("jpa-cfr-option-high");

        assertThat(option).isPresent();
        assertThat(option.get().getLabel()).isEqualTo("High");
        assertThat(option.get().getTaskCustomFieldId()).isEqualTo(FIELD_ID);
    }

    @Test
    void should_not_find_deleted_option_by_id() {
        Optional<TaskCustomFieldOption> deleted = taskCustomFieldOptionRepository.findByTaskCustomFieldOptionIdAndPassiveIdIsNull("jpa-cfr-option-old");

        assertThat(deleted).isEmpty();
        assertThat(testEntityManager.find(TaskCustomFieldOption.class, "jpa-cfr-option-old").getPassiveId()).isEqualTo("jpa-cfr-passive");
    }

    @Test
    void should_retrieve_active_options_of_field_in_order() {
        List<TaskCustomFieldOption> options = taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderAsc(FIELD_ID);

        assertThat(options)
                .extracting(TaskCustomFieldOption::getTaskCustomFieldOptionId)
                .containsExactly("jpa-cfr-option-high", "jpa-cfr-option-low");
    }

    @Test
    void should_retrieve_active_options_of_many_fields() {
        List<TaskCustomFieldOption> options = taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdInAndPassiveIdIsNullOrderByOrderAsc(List.of(FIELD_ID, "jpa-cfr-other-project-field"));

        assertThat(options)
                .extracting(TaskCustomFieldOption::getTaskCustomFieldOptionId)
                .containsExactlyInAnyOrder("jpa-cfr-option-high", "jpa-cfr-option-low", "jpa-cfr-option-other");
    }

    @Test
    void should_retrieve_no_options_for_unknown_field_ids() {
        List<TaskCustomFieldOption> options = taskCustomFieldOptionRepository.findAllByTaskCustomFieldIdInAndPassiveIdIsNullOrderByOrderAsc(List.of("jpa-cfr-unknown"));

        assertThat(options).isEmpty();
    }

    @Test
    void should_retrieve_last_active_option_of_field() {
        Optional<TaskCustomFieldOption> last = taskCustomFieldOptionRepository.findFirstByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderDesc(FIELD_ID);
        Optional<TaskCustomFieldOption> noOptions = taskCustomFieldOptionRepository.findFirstByTaskCustomFieldIdAndPassiveIdIsNullOrderByOrderDesc("jpa-cfr-project-reviewers");

        assertThat(last).map(TaskCustomFieldOption::getTaskCustomFieldOptionId).contains("jpa-cfr-option-low");
        assertThat(noOptions).isEmpty();
    }

    @Test
    void should_count_only_active_options_of_field() {
        long count = taskCustomFieldOptionRepository.countAllByTaskCustomFieldIdAndPassiveIdIsNull(FIELD_ID);

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_find_ids_with_label_ignoring_case_inside_the_field_only() {
        List<String> upperCase = taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase(FIELD_ID, "HIGH");
        List<String> otherField = taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase("jpa-cfr-other-project-field", "high");
        List<String> deletedLabel = taskCustomFieldOptionRepository.findAllActiveIdsWithLabelIgnoringCase(FIELD_ID, "old");

        assertThat(upperCase).containsExactly("jpa-cfr-option-high");
        assertThat(otherField).containsExactly("jpa-cfr-option-other");
        assertThat(deletedLabel).isEmpty();
    }
}
