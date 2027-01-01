package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.request.media.MediaUploadUrlRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskMediaResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_media_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_media_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskMediaControllerIT extends BaseIT {

    private static final String TASK_MEDIA_BASE_URL = "/v1/task/media";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String PROJECT_ID = "it-project";
    private static final String TASK_ID = "it-media-task";
    private static final String OTHER_TASK_ID = "it-media-other-task";
    private static final String SPEC_MEDIA_ID = "it-media-spec";
    private static final String DESIGN_MEDIA_ID = "it-media-design";
    private static final String OTHER_TASK_MEDIA_ID = "it-media-other";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_list_completed_active_attachments_of_task_oldest_first() {
        EntityExchangeResult<TaskMediaResponse> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskMediaResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<MediaDto> mediaList = result.getResponseBody().getData();
        assertThat(mediaList)
                .extracting(MediaDto::getMediaId, MediaDto::getOriginalName, MediaDto::getSize, MediaDto::getOwnerId)
                .containsExactly(
                        tuple(SPEC_MEDIA_ID, "spec.pdf", 100L, OWNER_ACCOUNT_ID),
                        tuple(DESIGN_MEDIA_ID, "design.png", 200L, MEMBER_ACCOUNT_ID));
    }

    @Test
    void should_refuse_attachment_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_attachment_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}", TASK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_completed_attachments_of_all_project_tasks_with_their_task() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/from-project/{projectId}?page=0", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext responseJson = readResponseJson(result);
        List<String> mediaIds = responseJson.read("$.data.content[*].media.mediaId");
        List<String> taskIds = responseJson.read("$.data.content[*].task.taskId");
        assertThat(mediaIds).containsExactly(SPEC_MEDIA_ID, DESIGN_MEDIA_ID, OTHER_TASK_MEDIA_ID);
        assertThat(taskIds).containsExactly(TASK_ID, TASK_ID, OTHER_TASK_ID);
    }

    @Test
    void should_refuse_project_attachment_listing_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/from-project/{projectId}?page=0", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_upload_url_when_workspace_is_not_pro() {
        MediaUploadUrlRequest request = new MediaUploadUrlRequest();
        request.setOriginalName("brief.pdf");
        request.setFileSize(1024L);
        request.setContentType("application/pdf");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}/upload-url", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_return_not_found_when_deleting_attachment_of_another_task() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}/delete/{mediaId}", TASK_ID, OTHER_TASK_MEDIA_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_visibility_change_of_attachment_of_another_task() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}/update-visibility/{mediaId}/{mediaVisibilityType}", TASK_ID, OTHER_TASK_MEDIA_ID, "PUBLIC")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_upload_notification_for_attachment_of_another_task() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}/upload-url/notify/{mediaId}", TASK_ID, OTHER_TASK_MEDIA_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_return_not_found_when_downloading_attachment_of_another_task() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}/download/{mediaId}", TASK_ID, OTHER_TASK_MEDIA_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_return_not_found_when_saving_attachment_of_another_task_as_file() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TASK_MEDIA_BASE_URL + "/{taskId}/download/{mediaId}?download=true", TASK_ID, OTHER_TASK_MEDIA_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private DocumentContext readResponseJson(EntityExchangeResult<BaseResponse> result) {
        byte[] responseBodyContent = result.getResponseBodyContent();
        String responseBody = new String(responseBodyContent, StandardCharsets.UTF_8);
        return JsonPath.parse(responseBody);
    }
}
