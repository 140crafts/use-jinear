package co.jinear.core.controller.richtext;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.request.task.TaskUpdateDescriptionRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskCommentResponse;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/workspace_file_upload_access_add.sql", "classpath:sql/task_add.sql", "classpath:sql/rich_text_task_image_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class RichTextTaskImageControllerIT extends BaseIT {

    private static final String UPLOAD_URL = "/v1/rich-text/image/{workspaceId}/upload/task-image";
    private static final String IMAGE_URL = "/v1/rich-text/image/task-image/";
    private static final String PRESIGNED_URL = "https://files.jinear.test/private/diagram.png?signature=1";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TASK_ID = "it-task-first";
    private static final String OTHER_TASK_ID = "it-task-second";
    private static final String TASK_HIDDEN_FROM_MEMBER_ID = "it-task-hidden-child";
    private static final String IMAGE_ID = "it-task-image";
    private static final String NOTE_IMAGE_ID = "it-note-image";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String IMAGE_NOT_VALID_ERROR_CODE = "11007";
    private static final String STORAGE_FULL_ERROR_CODE = "14006";
    private static final String PNG_CONTENT = "\u0089PNG\r\n\u001A\n body";

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @MockitoSpyBean
    private MediaRetrieveService mediaRetrieveService;

    private RestTestClient multipartRestTestClient;

    @BeforeEach
    void setUpUploadClientAndStorage() throws Exception {
        multipartRestTestClient = restTestClient.mutate()
                .configureMessageConverters(HttpMessageConverters.ClientBuilder::registerDefaults)
                .build();
        doReturn(URI.create(PRESIGNED_URL).toURL()).when(mediaRetrieveService).retrievePresignedPublicDownloadLink(any());
    }

    @Test
    void should_let_only_the_uploader_open_the_image_before_it_is_saved_in_a_task() {
        assertThat(openImage(OWNER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FOUND);
        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(openImage(OUTSIDER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_let_people_who_can_open_the_task_open_the_image_of_its_description() {
        saveDescriptionWithImage(TASK_ID);

        assertThat(openImage(OWNER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FOUND);
        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FOUND);
        assertThat(openImage(OUTSIDER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void should_refuse_a_project_member_who_can_not_see_the_task() {
        saveDescriptionWithImage(TASK_HIDDEN_FROM_MEMBER_ID);

        assertThat(openImage(OWNER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FOUND);
        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_keep_the_access_of_the_first_task_when_the_image_is_copied_to_another_task() {
        saveDescriptionWithImage(TASK_HIDDEN_FROM_MEMBER_ID);

        saveDescriptionWithImage(OTHER_TASK_ID);

        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_still_open_the_image_after_the_description_is_edited() {
        saveDescriptionWithImage(TASK_ID);

        saveDescriptionWithImage(TASK_ID);

        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FOUND);
    }

    @Test
    void should_open_the_image_of_a_comment_until_the_comment_is_deleted() {
        String commentId = addCommentWithImage();

        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.FOUND);
        assertThat(openImage(OUTSIDER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

        restTestClient.delete()
                .uri("/v1/task/comment/{commentId}", commentId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectStatus().isOk();

        assertThat(openImage(MEMBER_ACCOUNT_ID, IMAGE_ID)).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_not_open_an_image_without_session_or_an_image_of_a_note() {
        HttpStatusCode statusWithoutSession = openImage(buildGuestHeaders(), IMAGE_ID);

        assertThat(statusWithoutSession).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(openImage(OWNER_ACCOUNT_ID, NOTE_IMAGE_ID)).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_a_file_that_is_not_an_accepted_image() {
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>";

        assertUploadIsRefused(OWNER_ACCOUNT_ID, svg, "image/svg+xml", IMAGE_NOT_VALID_ERROR_CODE);
        assertUploadIsRefused(OWNER_ACCOUNT_ID, svg, "image/png", IMAGE_NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_upload_of_an_account_outside_the_workspace() {
        assertUploadIsRefused(OUTSIDER_ACCOUNT_ID, PNG_CONTENT, "image/png", NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_count_task_images_in_the_storage_of_the_workspace() {
        jdbcTemplate.update("UPDATE media SET \"size\" = ? WHERE media_id = ?", Long.MAX_VALUE / 2, IMAGE_ID);

        assertUploadIsRefused(OWNER_ACCOUNT_ID, PNG_CONTENT, "image/png", STORAGE_FULL_ERROR_CODE);
    }

    private void assertUploadIsRefused(String accountId, String content, String contentType, String errorCode) {
        EntityExchangeResult<BaseResponse> result = multipartRestTestClient.post()
                .uri(UPLOAD_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(buildImageBody(content, contentType))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(errorCode);
        Integer mediaCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM media", Integer.class);
        assertThat(mediaCount).isEqualTo(2);
    }

    private void saveDescriptionWithImage(String taskId) {
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription(buildTextWithImage());

        restTestClient.put()
                .uri("/v1/task/update/{taskId}/description", taskId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus().isOk();
    }

    private String addCommentWithImage() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment(buildTextWithImage());

        EntityExchangeResult<TaskCommentResponse> result = restTestClient.post()
                .uri("/v1/task/comment")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCommentResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        return result.getResponseBody().getCommentDto().getCommentId();
    }

    private String buildTextWithImage() {
        return "<p>Look at this</p><img src=\"https://api.jinear.test" + IMAGE_URL + IMAGE_ID + "\"><p>Thanks</p>";
    }

    private HttpStatusCode openImage(String accountId, String mediaId) {
        return openImage(buildMemberHeaders(accountId), mediaId);
    }

    private HttpStatusCode openImage(HttpHeaders httpHeaders, String mediaId) {
        EntityExchangeResult<byte[]> result = restTestClient.get()
                .uri(IMAGE_URL + mediaId)
                .headers(headers -> headers.addAll(httpHeaders))
                .exchange()
                .expectBody()
                .returnResult();
        if (HttpStatus.FOUND.equals(result.getStatus())) {
            assertThat(result.getResponseHeaders().getLocation()).isEqualTo(URI.create(PRESIGNED_URL));
        }
        return result.getStatus();
    }

    private MultiValueMap<String, Object> buildImageBody(String content, String contentType) {
        ByteArrayResource image = new ByteArrayResource(content.getBytes(StandardCharsets.ISO_8859_1)) {
            @Override
            public String getFilename() {
                return "diagram.png";
            }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(image, partHeaders));
        return body;
    }
}
