package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.vo.task.TaskMediaVo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_media_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_media_repository_revert.sql")
class TaskMediaRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-tmr-workspace";
    private static final String PROJECT_ID = "jpa-tmr-project";

    @Autowired
    private TaskMediaRepository taskMediaRepository;

    @Test
    void should_sum_completed_active_media_of_active_tasks_and_private_rich_text_images_in_workspace() {
        Long total = taskMediaRepository.sumAllMediaSizeForWorkspace(WORKSPACE_ID);

        assertThat(total).isEqualTo(100 + 200 + 50 + 30);
    }

    @Test
    void should_sum_zero_when_workspace_has_no_media() {
        Long total = taskMediaRepository.sumAllMediaSizeForWorkspace("jpa-tmr-empty-workspace");

        assertThat(total).isZero();
    }

    @Test
    void should_retrieve_completed_media_of_project_oldest_first_without_deleted_media_or_tasks() {
        Page<TaskMediaVo> page = taskMediaRepository.retrieveAllFromWorkspaceAndProject(WORKSPACE_ID, PROJECT_ID, MediaFileUploadStatusType.COMPLETED, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(vo -> vo.getMedia().getMediaId()).containsExactly("jpa-tmr-spec", "jpa-tmr-design");
        assertThat(page.getContent()).extracting(vo -> vo.getTask().getTaskId()).containsExactly("jpa-tmr-task", "jpa-tmr-assigned-task");
    }

    @Test
    void should_retrieve_media_by_upload_status() {
        Page<TaskMediaVo> page = taskMediaRepository.retrieveAllFromWorkspaceAndProject(WORKSPACE_ID, PROJECT_ID, MediaFileUploadStatusType.WAITING, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(vo -> vo.getMedia().getMediaId()).containsExactly("jpa-tmr-waiting");
    }

    @Test
    void should_apply_page_size_and_offset_to_project_media() {
        Page<TaskMediaVo> page = taskMediaRepository.retrieveAllFromWorkspaceAndProject(WORKSPACE_ID, PROJECT_ID, MediaFileUploadStatusType.COMPLETED, PageRequest.of(1, 1));

        assertThat(page.getContent()).extracting(vo -> vo.getMedia().getMediaId()).containsExactly("jpa-tmr-design");
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_retrieve_media_of_tasks_owned_by_requesting_account() {
        Page<TaskMediaVo> page = taskMediaRepository.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(WORKSPACE_ID, PROJECT_ID, "jpa-tmr-owner", MediaFileUploadStatusType.COMPLETED, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(vo -> vo.getMedia().getMediaId()).containsExactly("jpa-tmr-spec");
    }

    @Test
    void should_retrieve_media_of_tasks_assigned_to_requesting_account() {
        Page<TaskMediaVo> page = taskMediaRepository.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(WORKSPACE_ID, PROJECT_ID, "jpa-tmr-assignee", MediaFileUploadStatusType.COMPLETED, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(vo -> vo.getMedia().getMediaId()).containsExactly("jpa-tmr-design");
    }

    @Test
    void should_retrieve_no_media_when_account_neither_owns_nor_is_assigned() {
        Page<TaskMediaVo> page = taskMediaRepository.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(WORKSPACE_ID, PROJECT_ID, "jpa-tmr-stranger", MediaFileUploadStatusType.COMPLETED, PageRequest.of(0, 10));

        assertThat(page.getContent()).isEmpty();
    }
}
