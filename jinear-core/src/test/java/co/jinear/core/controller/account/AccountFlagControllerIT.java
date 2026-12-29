package co.jinear.core.controller.account;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.account.AccountFlagDto;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.model.request.account.AccountTourStateUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountRetrieveResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/account_flag_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AccountFlagControllerIT extends BaseIT {

    private static final String ACCOUNT_URL = "/v1/account";
    private static final String TOUR_STATE_URL = "/v1/account/flag/tour-state";
    private static final String WORKSPACE_MEMBERS_URL = "/v1/workspace/member/it-workspace/list";
    private static final String PROJECT_MEMBERS_URL = "/v1/project/member/list/it-project";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String INSERT_FLAG_SQL = "INSERT INTO account_flag (account_flag_id, account_id, flag_type, flag_value, idate) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";
    private static final String VALIDATION_ERROR_CODE = "99997";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_return_no_flags_for_an_account_without_a_flag() {
        assertThat(retrieveAccountFlags(OWNER_ACCOUNT_ID)).isEmpty();
    }

    @Test
    void should_return_the_stored_tour_state() {
        jdbcTemplate.update(INSERT_FLAG_SQL, "it-flag-tour", OWNER_ACCOUNT_ID, 0, AccountTourState.WAITING.getValue());

        List<AccountFlagDto> accountFlags = retrieveAccountFlags(OWNER_ACCOUNT_ID);
        assertThat(accountFlags).hasSize(1);
        AccountFlagDto accountFlagDto = accountFlags.getFirst();
        assertThat(accountFlagDto.getAccountFlagId()).isEqualTo("it-flag-tour");
        assertThat(accountFlagDto.getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(accountFlagDto.getFlagType()).isEqualTo(AccountFlagType.TOUR_STATE);
        assertThat(accountFlagDto.getFlagValue()).isEqualTo(AccountTourState.WAITING.getValue());
    }

    @Test
    void should_not_return_a_passive_flag() {
        jdbcTemplate.update(INSERT_FLAG_SQL, "it-flag-tour", OWNER_ACCOUNT_ID, 0, AccountTourState.WAITING.getValue());
        jdbcTemplate.update("UPDATE account_flag SET passive_id = 'it-passive' WHERE account_flag_id = 'it-flag-tour'");

        assertThat(retrieveAccountFlags(OWNER_ACCOUNT_ID)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {WORKSPACE_MEMBERS_URL, PROJECT_MEMBERS_URL})
    void should_not_show_the_flags_of_an_account_to_other_members(String memberListUrl) {
        jdbcTemplate.update(INSERT_FLAG_SQL, "it-flag-owner", OWNER_ACCOUNT_ID, 0, AccountTourState.WAITING.getValue());

        EntityExchangeResult<String> result = restTestClient.get()
                .uri(memberListUrl)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(String.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody()).contains(OWNER_ACCOUNT_ID).doesNotContain("TOUR_STATE");
    }

    @ParameterizedTest
    @EnumSource(value = AccountTourState.class, names = {"COMPLETED", "SKIPPED"})
    void should_update_the_waiting_tour_of_the_current_account_only(AccountTourState tourState) {
        jdbcTemplate.update(INSERT_FLAG_SQL, "it-flag-owner", OWNER_ACCOUNT_ID, 0, AccountTourState.WAITING.getValue());
        jdbcTemplate.update(INSERT_FLAG_SQL, "it-flag-member", MEMBER_ACCOUNT_ID, 0, AccountTourState.WAITING.getValue());
        HttpHeaders ownerHeaders = buildMemberHeaders(OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = updateTourState(ownerHeaders, tourState);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveTourStateValue(OWNER_ACCOUNT_ID)).isEqualTo(tourState.getValue());
        assertThat(retrieveTourStateValue(MEMBER_ACCOUNT_ID)).isEqualTo(AccountTourState.WAITING.getValue());
        assertThat(countFlags(OWNER_ACCOUNT_ID)).isEqualTo(1);
    }

    @Test
    void should_store_the_tour_state_of_an_account_without_a_flag() {
        HttpHeaders ownerHeaders = buildMemberHeaders(OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = updateTourState(ownerHeaders, AccountTourState.COMPLETED);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveTourStateValue(OWNER_ACCOUNT_ID)).isEqualTo(AccountTourState.COMPLETED.getValue());
    }

    @ParameterizedTest
    @EnumSource(value = AccountTourState.class, names = {"NOT_OFFERED", "WAITING"})
    void should_refuse_a_state_that_does_not_end_the_tour(AccountTourState tourState) {
        HttpHeaders ownerHeaders = buildMemberHeaders(OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = updateTourState(ownerHeaders, tourState);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(VALIDATION_ERROR_CODE);
        assertThat(countFlags(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_a_request_without_a_state() {
        HttpHeaders ownerHeaders = buildMemberHeaders(OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = updateTourState(ownerHeaders, null);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(countFlags(OWNER_ACCOUNT_ID)).isZero();
    }

    @Test
    void should_refuse_an_update_without_a_session() {
        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(TOUR_STATE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildRequest(AccountTourState.COMPLETED))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<BaseResponse> updateTourState(HttpHeaders accountHeaders, AccountTourState tourState) {
        return restTestClient.put()
                .uri(TOUR_STATE_URL)
                .headers(headers -> headers.addAll(accountHeaders))
                .body(buildRequest(tourState))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private AccountTourStateUpdateRequest buildRequest(AccountTourState tourState) {
        AccountTourStateUpdateRequest request = new AccountTourStateUpdateRequest();
        request.setTourState(tourState);
        return request;
    }

    private Integer retrieveTourStateValue(String accountId) {
        return retrieveAccountFlags(accountId).getFirst().getFlagValue();
    }

    private List<AccountFlagDto> retrieveAccountFlags(String accountId) {
        EntityExchangeResult<AccountRetrieveResponse> result = restTestClient.get()
                .uri(ACCOUNT_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(AccountRetrieveResponse.class)
                .returnResult();
        return result.getResponseBody().getAccountDto().getAccountFlags();
    }

    private Integer countFlags(String accountId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account_flag WHERE account_id = ?", Integer.class, accountId);
    }
}
