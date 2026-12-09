package co.jinear.core.controller.payments;

import co.jinear.core.configuration.BaseIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/payment_subscription_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/payment_subscription_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class PaymentInfoControllerIT extends BaseIT {

    private static final String SUBSCRIPTION_INFO_URL = "/v1/payments/info/workspace/{workspaceId}/subscription";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Test
    void should_retrieve_subscription_info_for_a_workspace_member() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_ID, buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode subscriptionInfo = result.getResponseBody().path("data");
        assertThat(subscriptionInfo.path("retrieveSubscriptionEditInfo").isObject()).isTrue();
        assertThat(subscriptionInfo.path("subscriptionPaymentInfoList").size()).isZero();
    }

    @Test
    void should_retrieve_subscription_info_for_the_workspace_owner() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_ID, buildMemberHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_refuse_subscription_info_when_account_is_not_a_workspace_member() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_ID, buildMemberHeaders(OUTSIDER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_subscription_info_when_workspace_has_no_subscription() {
        EntityExchangeResult<JsonNode> result = get(OUTSIDER_WORKSPACE_ID, buildMemberHeaders(OUTSIDER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_subscription_info_without_session() {
        EntityExchangeResult<JsonNode> result = get(WORKSPACE_ID, buildGuestHeaders());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> get(String workspaceId, HttpHeaders requestHeaders) {
        return restTestClient.get()
                .uri(SUBSCRIPTION_INFO_URL, workspaceId)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }
}
