package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskCommentResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_comment_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_comment_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskCommentControllerIT extends BaseIT {

    private static final String COMMENT_BASE_URL = "/v1/task/comment";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String TASK_ID = "it-comment-task";
    private static final String OWNER_COMMENT_ID = "it-comment-owner";
    private static final String MEMBER_COMMENT_ID = "it-comment-member";
    private static final String OTHER_TASK_COMMENT_ID = "it-comment-other";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String QUOTE_COMMENT_DIFFERENT_TASK_ERROR_CODE = "18401";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_add_comment_to_task() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment("<p>Ship it</p>");

        EntityExchangeResult<TaskCommentResponse> result = restTestClient.post()
                .uri(COMMENT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCommentResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        CommentDto commentDto = result.getResponseBody().getCommentDto();
        assertThat(commentDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(commentDto.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        DocumentContext commentsJson = listComments();
        List<String> commentIds = commentsJson.read("$.data.content[*].commentId");
        String lastCommentText = commentsJson.read("$.data.content[2].richText.value");
        String lastCommentRelatedObjectId = commentsJson.read("$.data.content[2].richText.relatedObjectId");
        assertThat(commentIds).containsExactly(OWNER_COMMENT_ID, MEMBER_COMMENT_ID, commentDto.getCommentId());
        assertThat(lastCommentText).contains("Ship it");
        assertThat(lastCommentRelatedObjectId).isEqualTo(commentDto.getCommentId());
        String ownerSessionId = jdbcTemplate.queryForObject("SELECT owner_session_id FROM comment WHERE comment_id = ?", String.class, commentDto.getCommentId());
        assertThat(ownerSessionId).isEqualTo("session-of-" + MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_show_the_client_name_only_on_a_comment_written_by_a_connected_client() {
        jdbcTemplate.update("INSERT INTO session_info (session_info_id, account_id, provider, client_name, idate) VALUES ('it-comment-session', ?, 'OAUTH_CONNECTION', 'Claude', CURRENT_TIMESTAMP)", OWNER_ACCOUNT_ID);
        jdbcTemplate.update("UPDATE comment SET owner_session_id = 'it-comment-session' WHERE comment_id = ?", OWNER_COMMENT_ID);

        DocumentContext commentsJson = listComments();

        List<String> clientNames = commentsJson.read("$.data.content[*].viaClientName");
        List<String> commentIdsWithClientName = commentsJson.read("$.data.content[?(@.viaClientName)].commentId");
        assertThat(clientNames).containsExactly("Claude");
        assertThat(commentIdsWithClientName).containsExactly(OWNER_COMMENT_ID);
    }

    @Test
    void should_add_comment_quoting_another_comment_of_same_task() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setQuoteCommentId(OWNER_COMMENT_ID);
        request.setComment("<p>Agreed</p>");

        EntityExchangeResult<TaskCommentResponse> result = restTestClient.post()
                .uri(COMMENT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCommentResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        DocumentContext commentsJson = listComments();
        String quotedCommentId = commentsJson.read("$.data.content[2].quote.commentId");
        String quotedCommentText = commentsJson.read("$.data.content[2].quote.richText.value");
        assertThat(quotedCommentId).isEqualTo(OWNER_COMMENT_ID);
        assertThat(quotedCommentText).isEqualTo("<p>Owner comment</p>");
    }

    @Test
    void should_refuse_comment_quoting_comment_of_another_task() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setQuoteCommentId(OTHER_TASK_COMMENT_ID);
        request.setComment("<p>Agreed</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(COMMENT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(QUOTE_COMMENT_DIFFERENT_TASK_ERROR_CODE);
        DocumentContext commentsJson = listComments();
        List<String> commentIds = commentsJson.read("$.data.content[*].commentId");
        assertThat(commentIds).containsExactly(OWNER_COMMENT_ID, MEMBER_COMMENT_ID);
    }

    @Test
    void should_return_not_found_when_quoted_comment_does_not_exist() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setQuoteCommentId("it-comment-unknown");
        request.setComment("<p>Agreed</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(COMMENT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_comment_when_text_is_blank() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(COMMENT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_comment_when_account_is_not_in_workspace() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment("<p>Hello</p>");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(COMMENT_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_list_comments_of_task_oldest_first() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(COMMENT_BASE_URL + "/from-task/{taskId}?page=0", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext commentsJson = readResponseJson(result);
        List<String> commentIds = commentsJson.read("$.data.content[*].commentId");
        List<String> ownerIds = commentsJson.read("$.data.content[*].ownerId");
        List<String> commentTexts = commentsJson.read("$.data.content[*].richText.value");
        List<String> ownerProfileAccountIds = commentsJson.read("$.data.content[*].owner.accountId");
        assertThat(commentIds).containsExactly(OWNER_COMMENT_ID, MEMBER_COMMENT_ID);
        assertThat(ownerIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(commentTexts).containsExactly("<p>Owner comment</p>", "<p>Member comment</p>");
        assertThat(ownerProfileAccountIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_comment_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(COMMENT_BASE_URL + "/from-task/{taskId}?page=0", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_delete_own_comment_and_keep_it_in_list_without_text() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(COMMENT_BASE_URL + "/{commentId}", MEMBER_COMMENT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext commentsJson = listComments();
        List<String> commentIds = commentsJson.read("$.data.content[*].commentId");
        Map<String, Object> deletedComment = commentsJson.read("$.data.content[1]");
        assertThat(commentIds).containsExactly(OWNER_COMMENT_ID, MEMBER_COMMENT_ID);
        assertThat(deletedComment).containsKey("passiveId").doesNotContainKey("richText");
        Map<String, Object> activity = jdbcTemplate.queryForMap("select project_id, performed_by, performed_by_session_id, related_object_id, old_state from workspace_activity where task_id = ? and activity_type = 'TASK_COMMENT_DELETED'", TASK_ID);
        assertThat(activity)
                .containsEntry("project_id", "it-project")
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("related_object_id", TASK_ID)
                .containsEntry("old_state", MEMBER_COMMENT_ID);
    }

    @Test
    void should_refuse_deleting_comment_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(COMMENT_BASE_URL + "/{commentId}", OWNER_COMMENT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        DocumentContext commentsJson = listComments();
        Map<String, Object> ownerComment = commentsJson.read("$.data.content[0]");
        String ownerCommentText = commentsJson.read("$.data.content[0].richText.value");
        assertThat(ownerComment).doesNotContainKey("passiveId");
        assertThat(ownerCommentText).isEqualTo("<p>Owner comment</p>");
    }

    @Test
    void should_refuse_deleting_comment_without_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(COMMENT_BASE_URL + "/{commentId}", OWNER_COMMENT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private DocumentContext listComments() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(COMMENT_BASE_URL + "/from-task/{taskId}?page=0", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return readResponseJson(result);
    }

    private DocumentContext readResponseJson(EntityExchangeResult<BaseResponse> result) {
        byte[] responseBodyContent = result.getResponseBodyContent();
        String responseBody = new String(responseBodyContent, StandardCharsets.UTF_8);
        return JsonPath.parse(responseBody);
    }
}
