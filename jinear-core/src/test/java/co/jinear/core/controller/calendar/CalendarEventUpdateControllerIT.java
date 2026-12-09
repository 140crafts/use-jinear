package co.jinear.core.controller.calendar;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.calendar.CalendarEventDateUpdateRequest;
import co.jinear.core.model.request.calendar.CalendarEventInitializeRequest;
import co.jinear.core.model.request.calendar.CalendarEventMoveRequest;
import co.jinear.core.model.request.calendar.CalendarEventTitleDescriptionUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/calendar_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/calendar_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class CalendarEventUpdateControllerIT extends BaseIT {

    private static final String UPDATE_URL = "/v1/calendar/event/update/from-external";
    private static final String DELETE_EVENT_URL = UPDATE_URL + "/calendar/{calendarId}/source/{sourceId}/event/{eventId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OWNER_CALENDAR_ID = "it-calendar-owner";
    private static final String SOURCE_ID = "it-source-primary";
    private static final String EVENT_ID = "it-external-event";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Test
    void should_refuse_date_update_when_account_is_not_a_calendar_member() {
        CalendarEventDateUpdateRequest request = buildDateUpdateRequest(OWNER_CALENDAR_ID);

        EntityExchangeResult<BaseResponse> result = updateDates(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_date_update_when_account_is_not_in_calendar_workspace() {
        CalendarEventDateUpdateRequest request = buildDateUpdateRequest(OWNER_CALENDAR_ID);

        EntityExchangeResult<BaseResponse> result = updateDates(OUTSIDER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_on_date_update_when_calendar_does_not_exist() {
        CalendarEventDateUpdateRequest request = buildDateUpdateRequest("it-calendar-missing");

        EntityExchangeResult<BaseResponse> result = updateDates(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_date_update_when_due_date_is_missing() {
        CalendarEventDateUpdateRequest request = buildDateUpdateRequest(OWNER_CALENDAR_ID);
        request.setDueDate(null);

        EntityExchangeResult<BaseResponse> result = updateDates(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_date_update_without_session() {
        CalendarEventDateUpdateRequest request = buildDateUpdateRequest(OWNER_CALENDAR_ID);

        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(UPDATE_URL + "/dates")
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_event_insert_when_account_is_not_a_calendar_member() {
        ZonedDateTime assignedDate = ZonedDateTime.now();
        ZonedDateTime dueDate = assignedDate.plusHours(1);
        CalendarEventInitializeRequest request = new CalendarEventInitializeRequest();
        request.setCalendarId(OWNER_CALENDAR_ID);
        request.setCalendarSourceId(SOURCE_ID);
        request.setSummary("Weekly sync");
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(UPDATE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_event_move_when_account_is_not_a_calendar_member() {
        CalendarEventMoveRequest request = new CalendarEventMoveRequest();
        request.setCalendarId(OWNER_CALENDAR_ID);
        request.setCalendarSourceId(SOURCE_ID);
        request.setTargetCalendarSourceId("it-source-secondary");
        request.setEventId(EVENT_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(UPDATE_URL + "/move")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_title_update_when_account_is_not_a_calendar_member() {
        CalendarEventTitleDescriptionUpdateRequest request = new CalendarEventTitleDescriptionUpdateRequest();
        request.setCalendarId(OWNER_CALENDAR_ID);
        request.setCalendarSourceId(SOURCE_ID);
        request.setCalendarEventId(EVENT_ID);
        request.setTitle("Renamed");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(UPDATE_URL + "/title-description")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_event_delete_when_account_is_not_a_calendar_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(DELETE_EVENT_URL, OWNER_CALENDAR_ID, SOURCE_ID, EVENT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    private CalendarEventDateUpdateRequest buildDateUpdateRequest(String calendarId) {
        ZonedDateTime assignedDate = ZonedDateTime.now();
        ZonedDateTime dueDate = assignedDate.plusHours(2);
        CalendarEventDateUpdateRequest request = new CalendarEventDateUpdateRequest();
        request.setCalendarId(calendarId);
        request.setCalendarSourceId(SOURCE_ID);
        request.setCalendarEventId(EVENT_ID);
        request.setAssignedDate(assignedDate);
        request.setDueDate(dueDate);
        return request;
    }

    private EntityExchangeResult<BaseResponse> updateDates(String accountId, CalendarEventDateUpdateRequest request) {
        return restTestClient.put()
                .uri(UPDATE_URL + "/dates")
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
