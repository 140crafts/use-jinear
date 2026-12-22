package co.jinear.core.manager.scheduledjob;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.fileoperation.MediaFileOperationServiceFactory;
import co.jinear.core.service.media.fileoperation.MediaFileOperationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_media_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/task_media_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class ScheduledJobManagerIT extends BaseIT {

    private static final String TASK_UPLOAD_NOTIFY_URL = "/v1/task/media/{taskId}/upload-url/notify/{mediaId}";
    private static final String MATERIAL_ACCESS_TYPE_URL = "/v1/material/operation/{materialId}/access-type/{accessType}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String TASK_ID = "it-media-task";
    private static final String WAITING_TASK_MEDIA_ID = "it-media-waiting";
    private static final String DRAFT_FILE_ID = "it-material-draft";
    private static final String DRAFT_MEDIA_ID = "it-media-draft";
    private static final String PUBLIC_BUCKET = "it-public";
    private static final String TASK_ACTIVITY_SQL = "select activity_type, performed_by, performed_by_session_id, related_object_id from workspace_activity where task_id = ?";
    private static final String MATERIAL_ACTIVITY_SQL = "select performed_by, performed_by_session_id, new_state from workspace_activity where material_id = ? and activity_type = 'MATERIAL_FILE_UPLOAD_COMPLETED'";
    private static final String MEDIA_SQL = "select upload_status, visibility, bucket_name from media where media_id = ?";

    @Autowired
    private ScheduledJobManager scheduledJobManager;
    @Autowired
    private MediaOperationService mediaOperationService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private MediaFileOperationServiceFactory mediaFileOperationServiceFactory;

    private final MediaFileOperationStrategy strategy = mock(MediaFileOperationStrategy.class);

    @BeforeEach
    void storeEveryFileInAFakeStorage() {
        doReturn(strategy).when(mediaFileOperationServiceFactory).getStrategy(any());
        when(strategy.doesObjectExists(anyString(), anyString())).thenReturn(true);
        when(strategy.makePublic(anyString(), anyString())).thenReturn(PUBLIC_BUCKET);
    }

    @Test
    void should_write_one_attachment_added_activity_when_the_job_completes_the_upload_before_the_client() {
        checkWaitingMedia();
        EntityExchangeResult<BaseResponse> result = notifyTaskMediaUploaded();
        checkWaitingMedia();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> activities = jdbcTemplate.queryForList(TASK_ACTIVITY_SQL, TASK_ID);
        assertThat(activities).hasSize(1);
        assertThat(activities.getFirst())
                .containsEntry("activity_type", "ATTACHMENT_ADDED")
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", null)
                .containsEntry("related_object_id", WAITING_TASK_MEDIA_ID);
    }

    @Test
    void should_write_one_attachment_added_activity_when_the_client_completes_the_upload_before_the_job() {
        notifyTaskMediaUploaded();
        checkWaitingMedia();

        List<Map<String, Object>> activities = jdbcTemplate.queryForList(TASK_ACTIVITY_SQL, TASK_ID);
        assertThat(activities).hasSize(1);
        assertThat(activities.getFirst()).containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID);
    }

    @Test
    void should_make_the_file_public_only_after_upload_when_access_type_changes_during_upload() {
        jdbcTemplate.update("update workspace set tier = 1 where workspace_id = 'it-workspace'");

        EntityExchangeResult<BaseResponse> result = updateDraftAccessType(MaterialAccessType.ANYONE_WITH_LINK);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(jdbcTemplate.queryForMap(MEDIA_SQL, DRAFT_MEDIA_ID))
                .containsEntry("upload_status", 0)
                .containsEntry("visibility", 0)
                .containsEntry("bucket_name", "it");
        verify(strategy, never()).makePublic(anyString(), anyString());

        checkWaitingMedia();

        assertThat(jdbcTemplate.queryForMap(MEDIA_SQL, DRAFT_MEDIA_ID))
                .containsEntry("upload_status", 1)
                .containsEntry("visibility", 0)
                .containsEntry("bucket_name", PUBLIC_BUCKET);
        assertThat(jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, DRAFT_FILE_ID))
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", null)
                .containsEntry("new_state", "draft.txt");
    }

    @Test
    void should_complete_an_upload_once_when_it_is_completed_at_the_same_time() {
        List<CompletableFuture<Boolean>> completions = IntStream.range(0, 4)
                .mapToObj(index -> CompletableFuture.supplyAsync(() -> mediaOperationService.updateAsUploadCompleted(DRAFT_MEDIA_ID)))
                .toList();

        List<Boolean> results = completions.stream()
                .map(CompletableFuture::join)
                .toList();

        assertThat(results).containsOnlyOnce(true);
    }

    private void checkWaitingMedia() {
        ScheduledJobManager synchronousScheduledJobManager = AopTestUtils.getTargetObject(scheduledJobManager);
        synchronousScheduledJobManager.checkAndUpdateWaitingForUploadMedia();
    }

    private EntityExchangeResult<BaseResponse> notifyTaskMediaUploaded() {
        return restTestClient.post()
                .uri(TASK_UPLOAD_NOTIFY_URL, TASK_ID, WAITING_TASK_MEDIA_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> updateDraftAccessType(MaterialAccessType materialAccessType) {
        return restTestClient.put()
                .uri(MATERIAL_ACCESS_TYPE_URL, DRAFT_FILE_ID, materialAccessType)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
