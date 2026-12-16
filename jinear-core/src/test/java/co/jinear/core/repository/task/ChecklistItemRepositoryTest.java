package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.ChecklistItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_checklist_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_checklist_repository_revert.sql")
class ChecklistItemRepositoryTest extends BaseJpaTest {

    @Autowired
    private ChecklistItemRepository checklistItemRepository;

    @Test
    void should_find_active_item_and_skip_deleted_item() {
        Optional<ChecklistItem> active = checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull("jpa-tcr-item-docs");
        Optional<ChecklistItem> deleted = checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull("jpa-tcr-item-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_find_deleted_item_when_passive_is_included() {
        Optional<ChecklistItem> deleted = checklistItemRepository.findByChecklistItemId("jpa-tcr-item-deleted");

        assertThat(deleted).isPresent();
    }

    @Test
    void should_check_item_and_leave_other_items_unchanged() {
        checklistItemRepository.updateChecked("jpa-tcr-item-docs", true);

        assertThat(checklistItemRepository.findById("jpa-tcr-item-docs").orElseThrow().getIsChecked()).isTrue();
        assertThat(checklistItemRepository.findById("jpa-tcr-item-tests").orElseThrow().getIsChecked()).isTrue();
        assertThat(checklistItemRepository.findById("jpa-tcr-item-deleted").orElseThrow().getIsChecked()).isFalse();
    }

    @Test
    void should_uncheck_item() {
        checklistItemRepository.updateChecked("jpa-tcr-item-tests", false);

        assertThat(checklistItemRepository.findById("jpa-tcr-item-tests").orElseThrow().getIsChecked()).isFalse();
    }

    @Test
    void should_not_change_checked_state_of_deleted_item() {
        checklistItemRepository.updateChecked("jpa-tcr-item-deleted", true);

        assertThat(checklistItemRepository.findById("jpa-tcr-item-deleted").orElseThrow().getIsChecked()).isFalse();
    }

    @Test
    void should_update_label_of_active_item_only() {
        checklistItemRepository.updateLabel("jpa-tcr-item-docs", "Write more docs");
        checklistItemRepository.updateLabel("jpa-tcr-item-deleted", "Changed");

        assertThat(checklistItemRepository.findById("jpa-tcr-item-docs").orElseThrow().getLabel()).isEqualTo("Write more docs");
        assertThat(checklistItemRepository.findById("jpa-tcr-item-tests").orElseThrow().getLabel()).isEqualTo("Write tests");
        assertThat(checklistItemRepository.findById("jpa-tcr-item-deleted").orElseThrow().getLabel()).isEqualTo("Old step");
    }
}
