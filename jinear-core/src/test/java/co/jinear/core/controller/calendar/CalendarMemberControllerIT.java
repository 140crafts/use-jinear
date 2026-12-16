package co.jinear.core.controller.calendar;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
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

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/calendar_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/calendar_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class CalendarMemberControllerIT extends BaseIT {

    private static final String MEMBERSHIPS_URL = "/v1/calendar/member/memberships/{workspaceId}";
    private static final String MEMBER_LIST_URL = "/v1/calendar/member/list/{calendarId}";
    private static final String MANAGE_URL = "/v1/calendar/member/{calendarId}/manage/{accountId}";
    private static final String ACTIVE_MEMBER_COUNT_SQL = "select count(*) from calendar_member where calendar_id = ? and account_id = ? and passive_id is null";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OWNER_CALENDAR_ID = "it-calendar-owner";
    private static final String MEMBER_CALENDAR_ID = "it-calendar-member";
    private static final String MEMBERSHIP_CALENDAR_IDS_PATH = "$.data[*].calendarId";
    private static final String MEMBERSHIP_CALENDAR_NAMES_PATH = "$.data[*].calendar.name";
    private static final String LISTED_ACCOUNT_IDS_PATH = "$.data.content[*].accountId";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String CANNOT_KICK_YOURSELF_ERROR_CODE = "50001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_calendars_the_account_is_member_of() {
        EntityExchangeResult<JsonNode> result = retrieveMemberships(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String body = result.getResponseBody().toString();
        List<String> calendarIds = JsonPath.read(body, MEMBERSHIP_CALENDAR_IDS_PATH);
        List<String> calendarNames = JsonPath.read(body, MEMBERSHIP_CALENDAR_NAMES_PATH);
        assertThat(calendarIds).containsExactly(MEMBER_CALENDAR_ID);
        assertThat(calendarNames).containsExactly("Member calendar");
    }

    @Test
    void should_refuse_memberships_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(MEMBERSHIPS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_list_members_of_a_calendar_for_a_calendar_member() {
        EntityExchangeResult<JsonNode> result = listMembers(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = JsonPath.read(result.getResponseBody().toString(), LISTED_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_member_list_when_account_is_not_a_calendar_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(MEMBER_LIST_URL, OWNER_CALENDAR_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_add_member_to_calendar_and_show_it_in_member_list_and_memberships() {
        EntityExchangeResult<BaseResponse> result = addMember(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> listResult = listMembers(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID);
        EntityExchangeResult<JsonNode> membershipsResult = retrieveMemberships(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = JsonPath.read(listResult.getResponseBody().toString(), LISTED_ACCOUNT_IDS_PATH);
        List<String> calendarIds = JsonPath.read(membershipsResult.getResponseBody().toString(), MEMBERSHIP_CALENDAR_IDS_PATH);
        assertThat(accountIds).containsExactlyInAnyOrder(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(calendarIds).containsExactlyInAnyOrder(MEMBER_CALENDAR_ID, OWNER_CALENDAR_ID);
    }

    @Test
    void should_refuse_adding_member_when_account_is_neither_calendar_owner_nor_workspace_admin() {
        EntityExchangeResult<BaseResponse> result = addMember(MEMBER_ACCOUNT_ID, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(memberCount).isZero();
    }

    @Test
    void should_add_member_when_account_is_calendar_owner_but_not_workspace_admin() {
        EntityExchangeResult<BaseResponse> result = addMember(MEMBER_ACCOUNT_ID, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(memberCount).isEqualTo(1L);
    }

    @Test
    void should_refuse_adding_member_when_account_is_workspace_admin_but_not_calendar_owner() {
        EntityExchangeResult<BaseResponse> result = addMember(OWNER_ACCOUNT_ID, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(memberCount).isZero();
    }

    @Test
    void should_return_not_found_on_add_when_calendar_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = addMember(OWNER_ACCOUNT_ID, "it-calendar-missing", MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_kick_member_from_calendar() {
        addMember(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = kickMember(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> listResult = listMembers(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(memberCount).isZero();
        List<String> accountIds = JsonPath.read(listResult.getResponseBody().toString(), LISTED_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_kicking_yourself() {
        EntityExchangeResult<BaseResponse> result = kickMember(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID, OWNER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, OWNER_CALENDAR_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CANNOT_KICK_YOURSELF_ERROR_CODE);
        assertThat(memberCount).isEqualTo(1L);
    }

    @Test
    void should_return_not_found_on_kick_when_account_is_not_a_calendar_member() {
        EntityExchangeResult<BaseResponse> result = kickMember(OWNER_ACCOUNT_ID, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_kick_when_account_is_neither_calendar_owner_nor_workspace_admin() {
        EntityExchangeResult<BaseResponse> result = kickMember(MEMBER_ACCOUNT_ID, OWNER_CALENDAR_ID, OWNER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, OWNER_CALENDAR_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(memberCount).isEqualTo(1L);
    }

    @Test
    void should_kick_member_when_account_is_calendar_owner_but_not_workspace_admin() {
        addMember(MEMBER_ACCOUNT_ID, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = kickMember(MEMBER_ACCOUNT_ID, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, MEMBER_CALENDAR_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(memberCount).isZero();
    }

    @Test
    void should_refuse_kick_when_account_is_workspace_admin_but_not_calendar_owner() {
        EntityExchangeResult<BaseResponse> result = kickMember(OWNER_ACCOUNT_ID, MEMBER_CALENDAR_ID, MEMBER_ACCOUNT_ID);
        Long memberCount = jdbcTemplate.queryForObject(ACTIVE_MEMBER_COUNT_SQL, Long.class, MEMBER_CALENDAR_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(memberCount).isEqualTo(1L);
    }

    @Test
    void should_refuse_adding_member_without_session() {
        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(MANAGE_URL, OWNER_CALENDAR_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> retrieveMemberships(String accountId) {
        return restTestClient.get()
                .uri(MEMBERSHIPS_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<JsonNode> listMembers(String accountId, String calendarId) {
        return restTestClient.get()
                .uri(MEMBER_LIST_URL, calendarId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> addMember(String currentAccountId, String calendarId, String accountId) {
        return restTestClient.post()
                .uri(MANAGE_URL, calendarId, accountId)
                .headers(headers -> headers.addAll(buildMemberHeaders(currentAccountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> kickMember(String currentAccountId, String calendarId, String accountId) {
        return restTestClient.delete()
                .uri(MANAGE_URL, calendarId, accountId)
                .headers(headers -> headers.addAll(buildMemberHeaders(currentAccountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
