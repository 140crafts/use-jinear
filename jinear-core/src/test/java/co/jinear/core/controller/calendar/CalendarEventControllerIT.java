package co.jinear.core.controller.calendar;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.calendar.CalendarShareableKeyResponse;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.JsonNode;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/calendar_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/calendar_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class CalendarEventControllerIT extends BaseIT {

    private static final String FILTER_URL = "/v1/calendar/event/filter";
    private static final String SHAREABLE_KEY_URL = "/v1/calendar/event/exports/workspace/{workspaceId}/key";
    private static final String SHAREABLE_KEY_REFRESH_URL = "/v1/calendar/event/exports/workspace/{workspaceId}/key/refresh";
    private static final String EXPORT_URL = "/v1/calendar/event/exports/{shareableKey}";
    private static final String COUNT_SHARE_KEYS_SQL = "select count(*) from calendar_share_key where account_id = ? and workspace_id = ? and passive_id is null";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OUTSIDER_PROJECT_ID = "it-project-outsider";
    private static final String PROJECT_ID = "it-project";
    private static final String PLANNING_TASK_ID = "it-task-planning";
    private static final String REVIEW_TASK_ID = "it-task-review";
    private static final String OWNER_SHAREABLE_KEY = "it-shareable-key-owner";
    private static final String FORMER_MEMBER_SHAREABLE_KEY = "it-shareable-key-former-member";
    private static final String EVENT_IDS_PATH = "$.data[*].calendarEventId";
    private static final String EVENT_SOURCE_TYPES_PATH = "$.data[*].calendarEventSourceType";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_return_dated_tasks_in_the_timespan_as_task_events() {
        CalendarEventFilterRequest request = buildFilterRequest();

        EntityExchangeResult<JsonNode> result = filter(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String body = result.getResponseBody().toString();
        List<String> eventIds = JsonPath.read(body, EVENT_IDS_PATH);
        List<String> sourceTypes = JsonPath.read(body, EVENT_SOURCE_TYPES_PATH);
        assertThat(eventIds).containsExactlyInAnyOrder(PLANNING_TASK_ID, REVIEW_TASK_ID);
        assertThat(sourceTypes).containsOnly("TASK");
    }

    @Test
    void should_return_the_same_task_events_for_a_project_member() {
        CalendarEventFilterRequest request = buildFilterRequest();
        request.setProjectIdList(List.of(PROJECT_ID));

        EntityExchangeResult<JsonNode> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> eventIds = JsonPath.read(result.getResponseBody().toString(), EVENT_IDS_PATH);
        assertThat(eventIds).containsExactlyInAnyOrder(PLANNING_TASK_ID, REVIEW_TASK_ID);
    }

    @Test
    void should_return_only_tasks_assigned_to_the_requested_assignee() {
        CalendarEventFilterRequest request = buildFilterRequest();
        request.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));

        EntityExchangeResult<JsonNode> result = filter(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> eventIds = JsonPath.read(result.getResponseBody().toString(), EVENT_IDS_PATH);
        assertThat(eventIds).containsExactly(PLANNING_TASK_ID);
    }

    @Test
    void should_refuse_filter_when_project_id_list_has_a_blank_element() {
        CalendarEventFilterRequest request = buildFilterRequest();
        request.setProjectIdList(List.of(PROJECT_ID, " "));

        EntityExchangeResult<BaseResponse> result = filterWithError(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_filter_when_account_is_not_in_a_requested_project() {
        CalendarEventFilterRequest request = buildFilterRequest();
        request.setProjectIdList(List.of(OUTSIDER_PROJECT_ID));

        EntityExchangeResult<BaseResponse> result = filterWithError(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_filter_when_account_is_not_in_workspace() {
        CalendarEventFilterRequest request = buildFilterRequest();

        EntityExchangeResult<BaseResponse> result = filterWithError(OUTSIDER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_filter_when_timespan_start_is_missing() {
        CalendarEventFilterRequest request = buildFilterRequest();
        request.setTimespanStart(null);

        EntityExchangeResult<BaseResponse> result = filterWithError(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_filter_without_session() {
        CalendarEventFilterRequest request = buildFilterRequest();

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(FILTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_return_the_existing_shareable_key() {
        EntityExchangeResult<CalendarShareableKeyResponse> result = retrieveShareableKey(OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getCalendarShareKeyDto().getShareableKey()).isEqualTo(OWNER_SHAREABLE_KEY);
        assertThat(result.getResponseBody().getCalendarShareKeyDto().getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(result.getResponseBody().getCalendarShareKeyDto().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_create_the_shareable_key_once_and_return_it_again() {
        EntityExchangeResult<CalendarShareableKeyResponse> firstResult = retrieveShareableKey(MEMBER_ACCOUNT_ID);
        EntityExchangeResult<CalendarShareableKeyResponse> secondResult = retrieveShareableKey(MEMBER_ACCOUNT_ID);
        Long keyCount = jdbcTemplate.queryForObject(COUNT_SHARE_KEYS_SQL, Long.class, MEMBER_ACCOUNT_ID, WORKSPACE_ID);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        String firstKey = firstResult.getResponseBody().getCalendarShareKeyDto().getShareableKey();
        String secondKey = secondResult.getResponseBody().getCalendarShareKeyDto().getShareableKey();
        assertThat(firstKey).isNotBlank();
        assertThat(secondKey).isEqualTo(firstKey);
        assertThat(keyCount).isEqualTo(1L);
    }

    @Test
    void should_refuse_shareable_key_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(SHAREABLE_KEY_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_replace_the_shareable_key_on_refresh_and_stop_the_old_key() {
        EntityExchangeResult<BaseResponse> refreshResult = refreshShareableKey(OWNER_ACCOUNT_ID);
        EntityExchangeResult<CalendarShareableKeyResponse> retrieveResult = retrieveShareableKey(OWNER_ACCOUNT_ID);
        EntityExchangeResult<String> oldKeyExportResult = export(OWNER_SHAREABLE_KEY);

        assertThat(refreshResult.getStatus()).isEqualTo(HttpStatus.OK);
        String newKey = retrieveResult.getResponseBody().getCalendarShareKeyDto().getShareableKey();
        assertThat(newKey).isNotBlank().isNotEqualTo(OWNER_SHAREABLE_KEY);
        assertThat(oldKeyExportResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_return_not_found_on_refresh_when_account_has_no_shareable_key() {
        EntityExchangeResult<BaseResponse> result = refreshShareableKey(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_export_task_events_of_the_key_owner_as_ics_without_session() {
        EntityExchangeResult<String> result = export(OWNER_SHAREABLE_KEY);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String body = result.getResponseBody();
        assertThat(body).startsWith("BEGIN:VCALENDAR");
        assertThat(body).contains("SUMMARY:Release planning");
        assertThat(body).contains("SUMMARY:Design review");
        assertThat(body).contains("URL:https://app.jinear.test/jinear-it/task/jit-1");
        assertThat(body).contains("URL:https://app.jinear.test/jinear-it/task/jit-2");
        assertThat(body).doesNotContain("Later work");
        assertThat(body).doesNotContain("Undated work");
        assertThat(body).doesNotContain("Outsider work");
    }

    @Test
    void should_return_not_found_on_export_with_unknown_key() {
        EntityExchangeResult<String> result = export("it-shareable-key-missing");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_export_when_key_owner_is_not_in_workspace() {
        EntityExchangeResult<String> result = export(FORMER_MEMBER_SHAREABLE_KEY);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    private CalendarEventFilterRequest buildFilterRequest() {
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime timespanEnd = now.plusDays(60);
        CalendarEventFilterRequest request = new CalendarEventFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTimespanStart(now);
        request.setTimespanEnd(timespanEnd);
        return request;
    }

    private EntityExchangeResult<JsonNode> filter(String accountId, CalendarEventFilterRequest request) {
        return restTestClient.post()
                .uri(FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> filterWithError(String accountId, CalendarEventFilterRequest request) {
        return restTestClient.post()
                .uri(FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<CalendarShareableKeyResponse> retrieveShareableKey(String accountId) {
        return restTestClient.get()
                .uri(SHAREABLE_KEY_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(CalendarShareableKeyResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> refreshShareableKey(String accountId) {
        return restTestClient.post()
                .uri(SHAREABLE_KEY_REFRESH_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<String> export(String shareableKey) {
        RestTestClient plainTextClient = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
        return plainTextClient.get()
                .uri(EXPORT_URL, shareableKey)
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }
}
