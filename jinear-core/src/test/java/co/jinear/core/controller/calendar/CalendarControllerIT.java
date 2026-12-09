package co.jinear.core.controller.calendar;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/calendar_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/calendar_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class CalendarControllerIT extends BaseIT {

    private static final String CALENDAR_URL = "/v1/calendar/{calendarId}";
    private static final String CALENDAR_PASSIVE_ID_SQL = "select passive_id from calendar where calendar_id = ?";
    private static final String CALENDAR_MEMBER_PASSIVE_IDS_SQL = "select passive_id from calendar_member where calendar_id = ?";
    private static final String PASSIVE_RESPONSIBLE_SQL = "select responsible_account_id from passive where passive_id = ?";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OWNER_CALENDAR_ID = "it-calendar-owner";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_make_calendar_and_its_members_passive_with_one_passive_owned_by_current_account() {
        EntityExchangeResult<BaseResponse> result = deleteCalendar(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID);
        String calendarPassiveId = jdbcTemplate.queryForObject(CALENDAR_PASSIVE_ID_SQL, String.class, OWNER_CALENDAR_ID);
        List<String> memberPassiveIds = jdbcTemplate.queryForList(CALENDAR_MEMBER_PASSIVE_IDS_SQL, String.class, OWNER_CALENDAR_ID);
        String responsibleAccountId = jdbcTemplate.queryForObject(PASSIVE_RESPONSIBLE_SQL, String.class, calendarPassiveId);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(calendarPassiveId).isNotNull();
        assertThat(memberPassiveIds).containsExactly(calendarPassiveId);
        assertThat(responsibleAccountId).isEqualTo(OWNER_ACCOUNT_ID);
    }

    @Test
    void should_return_not_found_on_delete_when_calendar_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = deleteCalendar(OWNER_ACCOUNT_ID, "it-calendar-missing");

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_delete_when_account_is_not_in_calendar_workspace() {
        EntityExchangeResult<BaseResponse> result = deleteCalendar(OUTSIDER_ACCOUNT_ID, OWNER_CALENDAR_ID);
        String calendarPassiveId = jdbcTemplate.queryForObject(CALENDAR_PASSIVE_ID_SQL, String.class, OWNER_CALENDAR_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(calendarPassiveId).isNull();
    }

    @Test
    void should_refuse_delete_without_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(CALENDAR_URL, OWNER_CALENDAR_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<BaseResponse> deleteCalendar(String accountId, String calendarId) {
        return restTestClient.delete()
                .uri(CALENDAR_URL, calendarId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
