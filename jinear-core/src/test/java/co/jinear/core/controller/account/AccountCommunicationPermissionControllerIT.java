package co.jinear.core.controller.account;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.request.account.SetCommunicationPermissionsRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.account.AccountCommunicationPermissionsResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/account_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AccountCommunicationPermissionControllerIT extends BaseIT {

    private static final String COMMUNICATION_PERMISSION_URL = "/v1/account/communication-permission";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String GENERATED_ACCOUNT_ID = "it-account-generated";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_retrieve_communication_permissions_of_current_account() {
        EntityExchangeResult<AccountCommunicationPermissionsResponse> result = restTestClient.get()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(AccountCommunicationPermissionsResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AccountCommunicationPermissionDto permissionDto = result.getResponseBody().getAccountCommunicationPermissionDto();
        assertThat(permissionDto.getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(permissionDto.getEmail()).isTrue();
        assertThat(permissionDto.getPushNotification()).isFalse();
    }

    @Test
    void should_initialize_default_communication_permissions_when_account_has_none() {
        EntityExchangeResult<AccountCommunicationPermissionsResponse> result = restTestClient.get()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(GENERATED_ACCOUNT_ID)))
                .exchange()
                .expectBody(AccountCommunicationPermissionsResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AccountCommunicationPermissionDto permissionDto = result.getResponseBody().getAccountCommunicationPermissionDto();
        assertThat(permissionDto.getAccountId()).isEqualTo(GENERATED_ACCOUNT_ID);
        assertThat(permissionDto.getEmail()).isTrue();
        assertThat(permissionDto.getPushNotification()).isFalse();
        Integer permissionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account_communication_permission WHERE account_id = ?", Integer.class, GENERATED_ACCOUNT_ID);
        assertThat(permissionCount).isEqualTo(1);
    }

    @Test
    void should_update_communication_permissions_of_current_account_only() {
        SetCommunicationPermissionsRequest request = new SetCommunicationPermissionsRequest();
        request.setEmail(Boolean.FALSE);
        request.setPushNotification(Boolean.TRUE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<AccountCommunicationPermissionsResponse> retrieveResult = restTestClient.get()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(AccountCommunicationPermissionsResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AccountCommunicationPermissionDto permissionDto = retrieveResult.getResponseBody().getAccountCommunicationPermissionDto();
        assertThat(permissionDto.getEmail()).isFalse();
        assertThat(permissionDto.getPushNotification()).isTrue();
        Boolean ownerEmailPermission = jdbcTemplate.queryForObject("SELECT email FROM account_communication_permission WHERE account_id = ?", Boolean.class, OWNER_ACCOUNT_ID);
        assertThat(ownerEmailPermission).isTrue();
    }

    @Test
    void should_create_communication_permissions_on_update_when_account_has_none() {
        SetCommunicationPermissionsRequest request = new SetCommunicationPermissionsRequest();
        request.setEmail(Boolean.FALSE);
        request.setPushNotification(Boolean.TRUE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(GENERATED_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer permissionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM account_communication_permission WHERE account_id = ?", Integer.class, GENERATED_ACCOUNT_ID);
        Boolean emailPermission = jdbcTemplate.queryForObject("SELECT email FROM account_communication_permission WHERE account_id = ?", Boolean.class, GENERATED_ACCOUNT_ID);
        Boolean pushNotificationPermission = jdbcTemplate.queryForObject("SELECT push_notification FROM account_communication_permission WHERE account_id = ?", Boolean.class, GENERATED_ACCOUNT_ID);
        assertThat(permissionCount).isEqualTo(1);
        assertThat(emailPermission).isFalse();
        assertThat(pushNotificationPermission).isTrue();
    }

    @Test
    void should_refuse_communication_permission_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_communication_permission_update_without_session() {
        SetCommunicationPermissionsRequest request = new SetCommunicationPermissionsRequest();

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(COMMUNICATION_PERMISSION_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
