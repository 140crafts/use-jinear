package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.Checklist;
import co.jinear.core.model.entity.task.ChecklistItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_checklist_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_checklist_repository_revert.sql")
class ChecklistRepositoryTest extends BaseJpaTest {

    @Autowired
    private ChecklistRepository checklistRepository;

    @Test
    void should_find_active_checklist_and_skip_deleted_checklist() {
        Optional<Checklist> active = checklistRepository.findByChecklistIdAndPassiveIdIsNull("jpa-tcr-checklist");
        Optional<Checklist> deleted = checklistRepository.findByChecklistIdAndPassiveIdIsNull("jpa-tcr-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_find_deleted_checklist_when_passive_is_included() {
        Optional<Checklist> deleted = checklistRepository.findByChecklistId("jpa-tcr-deleted");

        assertThat(deleted).isPresent();
        assertThat(deleted.get().getPassiveId()).isEqualTo("jpa-passive");
    }

    @Test
    void should_load_only_active_items_of_checklist() {
        Checklist checklist = checklistRepository.findByChecklistId("jpa-tcr-checklist").orElseThrow();

        assertThat(checklist.getChecklistItems()).extracting(ChecklistItem::getChecklistItemId).containsExactlyInAnyOrder("jpa-tcr-item-docs", "jpa-tcr-item-tests");
    }

    @Test
    void should_count_only_active_checklists_of_task() {
        long count = checklistRepository.countAllByTaskIdAndPassiveIdIsNull("jpa-tcr-task");
        long unknownTaskCount = checklistRepository.countAllByTaskIdAndPassiveIdIsNull("jpa-tcr-unknown-task");

        assertThat(count).isEqualTo(2);
        assertThat(unknownTaskCount).isZero();
    }
}
