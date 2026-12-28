package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_board_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_board_repository_revert.sql")
class TaskBoardRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-tbr-workspace";
    private static final String PROJECT_ID = "jpa-tbr-project";

    @Autowired
    private TaskBoardRepository taskBoardRepository;

    @Test
    void should_find_active_board_by_id_and_skip_deleted_board() {
        Optional<TaskBoard> active = taskBoardRepository.findByTaskBoardIdAndPassiveIdIsNull("jpa-tbr-sprint");
        Optional<TaskBoard> deleted = taskBoardRepository.findByTaskBoardIdAndPassiveIdIsNull("jpa-tbr-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_read_state_column_as_enum() {
        TaskBoard open = taskBoardRepository.findById("jpa-tbr-sprint").orElseThrow();
        TaskBoard closed = taskBoardRepository.findById("jpa-tbr-roadmap").orElseThrow();

        assertThat(open.getState()).isEqualTo(TaskBoardStateType.OPEN);
        assertThat(closed.getState()).isEqualTo(TaskBoardStateType.CLOSED);
    }

    @Test
    void should_find_only_active_boards_in_id_list() {
        List<TaskBoard> boards = taskBoardRepository.findAllByTaskBoardIdInAndPassiveIdIsNull(List.of("jpa-tbr-sprint", "jpa-tbr-deleted", "jpa-tbr-missing"));

        assertThat(boards).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-sprint");
    }

    @Test
    void should_page_project_boards_newest_first_without_deleted_boards() {
        Page<TaskBoard> page = taskBoardRepository.findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_ID, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-roadmap", "jpa-tbr-sprint");
    }

    @Test
    void should_apply_page_size_and_offset_to_project_boards() {
        Page<TaskBoard> secondPage = taskBoardRepository.findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_ID, PageRequest.of(1, 1));

        assertThat(secondPage.getContent()).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-sprint");
        assertThat(secondPage.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_exclude_given_boards_from_project_page() {
        Page<TaskBoard> page = taskBoardRepository.findAllByTaskBoardIdNotInAndWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(List.of("jpa-tbr-roadmap"), WORKSPACE_ID, PROJECT_ID, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-sprint");
    }

    @Test
    void should_filter_workspace_boards_by_title_ignoring_case_and_deleted_boards() {
        Page<TaskBoard> page = taskBoardRepository.findAllByWorkspaceIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, "%SPRINT%", PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-other-project", "jpa-tbr-sprint");
    }

    @Test
    void should_filter_project_boards_by_title_ignoring_case_and_deleted_boards() {
        Page<TaskBoard> page = taskBoardRepository.findAllByWorkspaceIdAndProjectIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_ID, "%sprint%", PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-sprint");
    }

    @Test
    void should_filter_project_boards_by_title_and_exclude_given_boards() {
        Page<TaskBoard> page = taskBoardRepository.findAllByTaskBoardIdNotInAndWorkspaceIdAndProjectIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(List.of("jpa-tbr-sprint"), WORKSPACE_ID, PROJECT_ID, "%o%", PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(TaskBoard::getTaskBoardId).containsExactly("jpa-tbr-roadmap");
    }

    @Test
    void should_count_active_boards_of_workspace_projects_and_ids() {
        long count = taskBoardRepository.countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(WORKSPACE_ID, List.of(PROJECT_ID), List.of("jpa-tbr-sprint", "jpa-tbr-deleted", "jpa-tbr-other-project", "jpa-tbr-other-workspace"));

        assertThat(count).isEqualTo(1);
    }
}
