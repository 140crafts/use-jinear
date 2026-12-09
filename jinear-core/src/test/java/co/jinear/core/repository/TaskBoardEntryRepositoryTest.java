package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_board_entry_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_board_entry_repository_revert.sql")
class TaskBoardEntryRepositoryTest extends BaseJpaTest {

    private static final String BOARD_ID = "jpa-tber-board";

    @Autowired
    private TaskBoardEntryRepository taskBoardEntryRepository;

    @Test
    void should_find_active_entry_by_id_and_skip_deleted_entry() {
        Optional<TaskBoardEntry> active = taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull("jpa-tber-e0");
        Optional<TaskBoardEntry> deleted = taskBoardEntryRepository.findByTaskBoardEntryIdAndPassiveIdIsNull("jpa-tber-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_find_active_entry_by_task_and_board() {
        Optional<TaskBoardEntry> entry = taskBoardEntryRepository.findByTaskIdAndTaskBoardIdAndPassiveIdIsNull("jpa-tber-task-1", BOARD_ID);
        Optional<TaskBoardEntry> otherBoard = taskBoardEntryRepository.findByTaskIdAndTaskBoardIdAndPassiveIdIsNull("jpa-tber-task-1", "jpa-tber-board-2");

        assertThat(entry).map(TaskBoardEntry::getTaskBoardEntryId).contains("jpa-tber-e0");
        assertThat(otherBoard).isEmpty();
    }

    @Test
    void should_list_active_entries_of_task_newest_first_with_page_limit() {
        List<TaskBoardEntry> entries = taskBoardEntryRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-tber-task-2", PageRequest.of(0, 10));
        List<TaskBoardEntry> limited = taskBoardEntryRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-tber-task-2", PageRequest.of(0, 1));

        assertThat(entries).extracting(TaskBoardEntry::getTaskBoardEntryId).containsExactly("jpa-tber-other-board", "jpa-tber-e1");
        assertThat(limited).extracting(TaskBoardEntry::getTaskBoardEntryId).containsExactly("jpa-tber-other-board");
    }

    @Test
    void should_ignore_deleted_entries_when_listing_entries_of_task() {
        List<TaskBoardEntry> entries = taskBoardEntryRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-tber-task-1", PageRequest.of(0, 10));

        assertThat(entries).extracting(TaskBoardEntry::getTaskBoardEntryId).containsExactly("jpa-tber-e0");
    }

    @Test
    void should_find_active_entry_with_highest_order_in_board() {
        Optional<TaskBoardEntry> last = taskBoardEntryRepository.findFirstByTaskBoardIdAndPassiveIdIsNullOrderByOrderDesc(BOARD_ID);

        assertThat(last).map(TaskBoardEntry::getTaskBoardEntryId).contains("jpa-tber-e3");
    }

    @Test
    void should_find_nothing_when_board_has_no_entries() {
        Optional<TaskBoardEntry> last = taskBoardEntryRepository.findFirstByTaskBoardIdAndPassiveIdIsNullOrderByOrderDesc("jpa-tber-empty-board");

        assertThat(last).isEmpty();
    }

    @Test
    void should_shift_entries_down_when_moving_entry_upward() {
        taskBoardEntryRepository.updateOrderUpward(BOARD_ID, 3, 1);

        assertThat(orderOf("jpa-tber-e0")).isEqualTo(0);
        assertThat(orderOf("jpa-tber-e1")).isEqualTo(2);
        assertThat(orderOf("jpa-tber-e2")).isEqualTo(3);
        assertThat(orderOf("jpa-tber-e3")).isEqualTo(3);
    }

    @Test
    void should_shift_entries_up_when_moving_entry_downward() {
        taskBoardEntryRepository.updateOrderDownward(BOARD_ID, 0, 2);

        assertThat(orderOf("jpa-tber-e0")).isEqualTo(0);
        assertThat(orderOf("jpa-tber-e1")).isEqualTo(0);
        assertThat(orderOf("jpa-tber-e2")).isEqualTo(1);
        assertThat(orderOf("jpa-tber-e3")).isEqualTo(3);
    }

    @Test
    void should_not_touch_deleted_entries_or_other_boards_when_updating_order() {
        taskBoardEntryRepository.updateOrderUpward(BOARD_ID, 10, 0);

        assertThat(orderOf("jpa-tber-deleted")).isEqualTo(9);
        assertThat(orderOf("jpa-tber-other-board")).isEqualTo(1);
        assertThat(orderOf("jpa-tber-e0")).isEqualTo(1);
    }

    @Test
    void should_change_nothing_when_order_range_is_empty() {
        taskBoardEntryRepository.updateOrderUpward(BOARD_ID, 2, 2);
        taskBoardEntryRepository.updateOrderDownward(BOARD_ID, 2, 2);

        assertThat(orderOf("jpa-tber-e0")).isEqualTo(0);
        assertThat(orderOf("jpa-tber-e1")).isEqualTo(1);
        assertThat(orderOf("jpa-tber-e2")).isEqualTo(2);
        assertThat(orderOf("jpa-tber-e3")).isEqualTo(3);
    }

    private int orderOf(String entryId) {
        return taskBoardEntryRepository.findById(entryId).orElseThrow().getOrder();
    }
}
