package co.jinear.core.controller.notification;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.workspace.WorkspacePrefetchRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notification.RetrieveUnreadNotificationEventCountResponse;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notification_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/notification_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NotificationEventControllerIT extends BaseIT {

    private static final String NOTIFICATIONS_URL = "/v1/notification/event/{workspaceId}";
    private static final String PROJECT_NOTIFICATIONS_URL = "/v1/notification/event/{workspaceId}/project/{projectId}";
    private static final String UNREAD_COUNT_URL = "/v1/notification/event/{workspaceId}/unread-count";
    private static final String PREFETCH_URL = "/v1/workspace/prefetch";
    private static final String IS_READ_SQL = "select is_read from notification_event where notification_event_id = ?";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String OUTSIDER_PROJECT_ID = "it-project-outsider";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String NOTIFICATION_IDS_PATH = "$.data.content[*].notificationEventId";
    private static final String NOTIFICATION_TYPES_PATH = "$.data.content[*].notificationType";
    private static final String NOTIFICATION_TASK_IDS_PATH = "$.data.content[*].taskId";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_notifications_of_the_account_newest_first_without_messages_and_deleted_ones() {
        EntityExchangeResult<JsonNode> result = retrieveNotifications(OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String body = result.getResponseBody().toString();
        List<String> notificationIds = JsonPath.read(body, NOTIFICATION_IDS_PATH);
        List<String> notificationTypes = JsonPath.read(body, NOTIFICATION_TYPES_PATH);
        assertThat(notificationIds).containsExactly("it-notification-task-closed", "it-notification-task-created", "it-notification-read");
        assertThat(notificationTypes).containsExactly("TASK_CLOSED", "TASK_INITIALIZED", "TASK_NEW_COMMENT");
    }

    @Test
    void should_return_the_task_id_of_notifications_that_have_a_task() {
        EntityExchangeResult<JsonNode> result = retrieveNotifications(OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> taskIds = JsonPath.read(result.getResponseBody().toString(), NOTIFICATION_TASK_IDS_PATH);
        assertThat(taskIds).containsExactly("it-notification-task");
    }

    @Test
    void should_mark_listed_workspace_notifications_as_read() {
        EntityExchangeResult<JsonNode> result = retrieveNotifications(OWNER_ACCOUNT_ID);
        EntityExchangeResult<RetrieveUnreadNotificationEventCountResponse> countResult = retrieveUnreadCount(OWNER_ACCOUNT_ID);
        Boolean otherWorkspaceIsRead = jdbcTemplate.queryForObject(IS_READ_SQL, Boolean.class, "it-notification-other-workspace");
        Boolean memberNotificationIsRead = jdbcTemplate.queryForObject(IS_READ_SQL, Boolean.class, "it-notification-member");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(countResult.getResponseBody().getUnreadNotificationCount()).isZero();
        assertThat(otherWorkspaceIsRead).isFalse();
        assertThat(memberNotificationIsRead).isFalse();
    }

    @Test
    void should_keep_notifications_unread_when_workspace_is_prefetched() {
        WorkspacePrefetchRequest request = new WorkspacePrefetchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setCalendarTimespans(List.of());
        request.setMaterialFilters(List.of());
        Long unreadCountBeforePrefetch = retrieveUnreadCount(OWNER_ACCOUNT_ID).getResponseBody().getUnreadNotificationCount();

        EntityExchangeResult<JsonNode> result = restTestClient.post()
                .uri(PREFETCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String body = result.getResponseBody().toString();
        List<String> prefetchedNotificationIds = JsonPath.read(body, "$.data.notifications.data.content[*].notificationEventId");
        Integer prefetchedUnreadCount = JsonPath.read(body, "$.data.unreadNotificationCount.unreadNotificationCount");
        Long unreadCountAfterPrefetch = retrieveUnreadCount(OWNER_ACCOUNT_ID).getResponseBody().getUnreadNotificationCount();
        assertThat(prefetchedNotificationIds).contains("it-notification-task-closed", "it-notification-task-created");
        assertThat(unreadCountBeforePrefetch).isPositive();
        assertThat(prefetchedUnreadCount.longValue()).isEqualTo(unreadCountBeforePrefetch);
        assertThat(unreadCountAfterPrefetch).isEqualTo(unreadCountBeforePrefetch);
    }

    @Test
    void should_return_unread_count_without_deleted_notifications() {
        EntityExchangeResult<RetrieveUnreadNotificationEventCountResponse> result = retrieveUnreadCount(OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getUnreadNotificationCount()).isEqualTo(3L);
    }

    @Test
    void should_list_project_notifications_of_the_account() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(PROJECT_NOTIFICATIONS_URL, WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> notificationIds = JsonPath.read(result.getResponseBody().toString(), NOTIFICATION_IDS_PATH);
        assertThat(notificationIds).containsExactly("it-notification-task-created", "it-notification-read");
    }

    @Test
    void should_mark_listed_project_notifications_as_read() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(PROJECT_NOTIFICATIONS_URL, WORKSPACE_ID, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
        EntityExchangeResult<RetrieveUnreadNotificationEventCountResponse> countResult = retrieveUnreadCount(OWNER_ACCOUNT_ID);
        Boolean projectNotificationIsRead = jdbcTemplate.queryForObject(IS_READ_SQL, Boolean.class, "it-notification-task-created");
        Boolean noProjectNotificationIsRead = jdbcTemplate.queryForObject(IS_READ_SQL, Boolean.class, "it-notification-task-closed");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(projectNotificationIsRead).isTrue();
        assertThat(noProjectNotificationIsRead).isFalse();
        assertThat(countResult.getResponseBody().getUnreadNotificationCount()).isEqualTo(1L);
    }

    @Test
    void should_list_only_own_notifications_for_a_member() {
        EntityExchangeResult<JsonNode> result = retrieveNotifications(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> notificationIds = JsonPath.read(result.getResponseBody().toString(), NOTIFICATION_IDS_PATH);
        assertThat(notificationIds).containsExactly("it-notification-member");
    }

    @Test
    void should_refuse_project_notifications_when_account_has_no_project_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(PROJECT_NOTIFICATIONS_URL, WORKSPACE_ID, OUTSIDER_PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_notifications_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTIFICATIONS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_unread_count_when_account_is_not_in_workspace() {
        EntityExchangeResult<RetrieveUnreadNotificationEventCountResponse> result = retrieveUnreadCount(OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_notifications_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(NOTIFICATIONS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> retrieveNotifications(String accountId) {
        return restTestClient.get()
                .uri(NOTIFICATIONS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<RetrieveUnreadNotificationEventCountResponse> retrieveUnreadCount(String accountId) {
        return restTestClient.get()
                .uri(UNREAD_COUNT_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(RetrieveUnreadNotificationEventCountResponse.class)
                .returnResult();
    }
}
