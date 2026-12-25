package co.jinear.core.controller.account;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.account.AccountDeleteEligibilityDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountDeletionEligibilityResponse;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class AccountDeleteControllerIT extends BaseIT {

    private static final String ACCOUNT_DELETE_URL = "/v1/account/delete";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String MEMBER_EMAIL = "member@jinear.test";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String UNKNOWN_ERROR_CODE = "99999";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_eligibility_as_not_eligible_when_account_owns_workspace_with_other_members() {
        EntityExchangeResult<AccountDeletionEligibilityResponse> result = restTestClient.get()
                .uri(ACCOUNT_DELETE_URL + "/eligibility")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(AccountDeletionEligibilityResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AccountDeleteEligibilityDto eligibilityDto = result.getResponseBody().getAccountDeleteEligibilityDto();
        assertThat(eligibilityDto.isEligible()).isFalse();
        assertThat(eligibilityDto.getWorkspacesWithActiveMembers())
                .extracting(DetailedWorkspaceMemberDto::getWorkspaceId)
                .containsExactly(WORKSPACE_ID);
    }

    @Test
    void should_retrieve_eligibility_as_eligible_when_account_is_only_a_member() {
        EntityExchangeResult<AccountDeletionEligibilityResponse> result = restTestClient.get()
                .uri(ACCOUNT_DELETE_URL + "/eligibility")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(AccountDeletionEligibilityResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AccountDeleteEligibilityDto eligibilityDto = result.getResponseBody().getAccountDeleteEligibilityDto();
        assertThat(eligibilityDto.isEligible()).isTrue();
        assertThat(eligibilityDto.getWorkspacesWithActiveMembers()).isEmpty();
    }

    @Test
    void should_retrieve_eligibility_as_eligible_when_account_owns_only_a_single_member_workspace() {
        EntityExchangeResult<AccountDeletionEligibilityResponse> result = restTestClient.get()
                .uri(ACCOUNT_DELETE_URL + "/eligibility")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(AccountDeletionEligibilityResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getAccountDeleteEligibilityDto().isEligible()).isTrue();
    }

    @Test
    void should_send_account_delete_email_with_a_deletion_token() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACCOUNT_DELETE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer tokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM token WHERE related_object = ? AND token_type = 'ACCOUNT_DELETION'", Integer.class, MEMBER_EMAIL);
        Boolean ghost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, MEMBER_ACCOUNT_ID);
        assertThat(tokenCount).isEqualTo(1);
        assertThat(ghost).isFalse();
    }

    @Test
    void should_refuse_account_delete_email_when_account_is_not_eligible() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(ACCOUNT_DELETE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        Integer tokenCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM token", Integer.class);
        assertThat(tokenCount).isZero();
    }

    @Test
    void should_anonymize_account_and_expire_jwt_cookie_when_deletion_is_confirmed() {
        String deletionToken = sendAccountDeleteEmail(MEMBER_ACCOUNT_ID, MEMBER_EMAIL);

        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(ACCOUNT_DELETE_URL + "/confirm/{token}", deletionToken)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Boolean ghost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, MEMBER_ACCOUNT_ID);
        String email = jdbcTemplate.queryForObject("SELECT email FROM account WHERE account_id = ?", String.class, MEMBER_ACCOUNT_ID);
        Integer activeWorkspaceMembershipCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE account_id = ? AND passive_id IS NULL", Integer.class, MEMBER_ACCOUNT_ID);
        Integer activeProjectMembershipCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM project_member WHERE account_id = ? AND passive_id IS NULL", Integer.class, MEMBER_ACCOUNT_ID);
        ResponseCookie jwtCookie = result.getResponseCookies().getFirst(JwtHelper.JWT_COOKIE);
        assertThat(ghost).isTrue();
        assertThat(email).isEmpty();
        assertThat(activeWorkspaceMembershipCount).isZero();
        assertThat(activeProjectMembershipCount).isZero();
        assertThat(jwtCookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }

    @Test
    void should_refuse_deletion_confirmation_when_token_belongs_to_another_account() {
        String deletionToken = sendAccountDeleteEmail(MEMBER_ACCOUNT_ID, MEMBER_EMAIL);

        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(ACCOUNT_DELETE_URL + "/confirm/{token}", deletionToken)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        Boolean memberGhost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, MEMBER_ACCOUNT_ID);
        Boolean outsiderGhost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, OUTSIDER_ACCOUNT_ID);
        assertThat(memberGhost).isFalse();
        assertThat(outsiderGhost).isFalse();
    }

    @Test
    void should_refuse_deletion_confirmation_when_token_is_unknown() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(ACCOUNT_DELETE_URL + "/confirm/{token}", "unknown-deletion-token")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        Boolean ghost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, MEMBER_ACCOUNT_ID);
        assertThat(ghost).isFalse();
    }

    @Test
    void should_anonymize_account_without_confirmation_when_account_is_eligible() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(ACCOUNT_DELETE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Boolean ghost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, OUTSIDER_ACCOUNT_ID);
        String email = jdbcTemplate.queryForObject("SELECT email FROM account WHERE account_id = ?", String.class, OUTSIDER_ACCOUNT_ID);
        Integer activeWorkspaceMembershipCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM workspace_member WHERE account_id = ? AND passive_id IS NULL", Integer.class, OUTSIDER_ACCOUNT_ID);
        Integer userActionPassiveCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM passive WHERE responsible_account_id = ? AND reason_type = 'USER_ACTION'", Integer.class, OUTSIDER_ACCOUNT_ID);
        assertThat(ghost).isTrue();
        assertThat(email).isEmpty();
        assertThat(activeWorkspaceMembershipCount).isZero();
        assertThat(userActionPassiveCount).isPositive();
    }

    @Test
    void should_refuse_deletion_without_confirmation_when_account_is_not_eligible() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(ACCOUNT_DELETE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        Boolean ghost = jdbcTemplate.queryForObject("SELECT ghost FROM account WHERE account_id = ?", Boolean.class, OWNER_ACCOUNT_ID);
        assertThat(ghost).isFalse();
    }

    @Test
    void should_refuse_deletion_without_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(ACCOUNT_DELETE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private String sendAccountDeleteEmail(String accountId, String email) {
        restTestClient.post()
                .uri(ACCOUNT_DELETE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        return jdbcTemplate.queryForObject("SELECT unique_token FROM token WHERE related_object = ? AND token_type = 'ACCOUNT_DELETION'", String.class, email);
    }
}
