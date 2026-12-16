package co.jinear.core.controller.material;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class MaterialAccessControllerIT extends BaseIT {

    private static final String ACCESS_LIST_URL = "/v1/material/access/{materialId}";
    private static final String ACCOUNT_ACCESS_URL = "/v1/material/access/{materialId}/account/{accountId}";
    private static final String MATERIAL_URL = "/v1/material/{materialId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String SHARED_FOLDER_ID = "it-material-shared";
    private static final String RESTRICTED_FOLDER_ID = "it-material-restricted";
    private static final String ACCESS_ACCOUNT_IDS_PATH = "$.data.content[*].accountId";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_VALID_ERROR_CODE = "003";

    @Test
    void should_retrieve_access_list_oldest_first() {
        EntityExchangeResult<JsonNode> result = retrieveAccessList(MEMBER_ACCOUNT_ID, SHARED_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = JsonPath.read(result.getResponseBody().toString(), ACCESS_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_give_access_to_member_and_let_member_read_the_material() {
        EntityExchangeResult<BaseResponse> result = giveAccess(OWNER_ACCOUNT_ID, RESTRICTED_FOLDER_ID, MEMBER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> accessListResult = retrieveAccessList(OWNER_ACCOUNT_ID, RESTRICTED_FOLDER_ID);
        EntityExchangeResult<BaseResponse> retrieveResult = retrieveMaterial(MEMBER_ACCOUNT_ID, RESTRICTED_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = JsonPath.read(accessListResult.getResponseBody().toString(), ACCESS_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        assertThat(retrieveResult.getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_not_duplicate_access_when_it_is_given_twice() {
        EntityExchangeResult<BaseResponse> firstResult = giveAccess(OWNER_ACCOUNT_ID, RESTRICTED_FOLDER_ID, MEMBER_ACCOUNT_ID);
        EntityExchangeResult<BaseResponse> secondResult = giveAccess(OWNER_ACCOUNT_ID, RESTRICTED_FOLDER_ID, MEMBER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> accessListResult = retrieveAccessList(OWNER_ACCOUNT_ID, RESTRICTED_FOLDER_ID);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(secondResult.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = JsonPath.read(accessListResult.getResponseBody().toString(), ACCESS_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_giving_access_when_member_is_not_the_owner() {
        EntityExchangeResult<BaseResponse> result = giveAccess(MEMBER_ACCOUNT_ID, SHARED_FOLDER_ID, OUTSIDER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> accessListResult = retrieveAccessList(OWNER_ACCOUNT_ID, SHARED_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        List<String> accountIds = JsonPath.read(accessListResult.getResponseBody().toString(), ACCESS_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_revoke_access_of_member_and_stop_member_reading_the_material() {
        EntityExchangeResult<BaseResponse> result = revokeAccess(OWNER_ACCOUNT_ID, SHARED_FOLDER_ID, MEMBER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> accessListResult = retrieveAccessList(OWNER_ACCOUNT_ID, SHARED_FOLDER_ID);
        EntityExchangeResult<BaseResponse> retrieveResult = retrieveMaterial(MEMBER_ACCOUNT_ID, SHARED_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> accountIds = JsonPath.read(accessListResult.getResponseBody().toString(), ACCESS_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID);
        assertThat(retrieveResult.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_revoking_access_of_the_material_owner() {
        EntityExchangeResult<BaseResponse> result = revokeAccess(OWNER_ACCOUNT_ID, SHARED_FOLDER_ID, OWNER_ACCOUNT_ID);
        EntityExchangeResult<JsonNode> accessListResult = retrieveAccessList(OWNER_ACCOUNT_ID, SHARED_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
        List<String> accountIds = JsonPath.read(accessListResult.getResponseBody().toString(), ACCESS_ACCOUNT_IDS_PATH);
        assertThat(accountIds).containsExactly(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_revoking_access_when_member_is_not_the_owner() {
        EntityExchangeResult<BaseResponse> result = revokeAccess(MEMBER_ACCOUNT_ID, SHARED_FOLDER_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_access_list_when_member_cannot_read_the_material() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(ACCESS_LIST_URL, RESTRICTED_FOLDER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_access_list_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(ACCESS_LIST_URL, SHARED_FOLDER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_giving_access_without_session() {
        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(ACCOUNT_ACCESS_URL, SHARED_FOLDER_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> retrieveAccessList(String accountId, String materialId) {
        return restTestClient.get()
                .uri(ACCESS_LIST_URL, materialId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> giveAccess(String currentAccountId, String materialId, String accountId) {
        return restTestClient.post()
                .uri(ACCOUNT_ACCESS_URL, materialId, accountId)
                .headers(headers -> headers.addAll(buildMemberHeaders(currentAccountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> revokeAccess(String currentAccountId, String materialId, String accountId) {
        return restTestClient.delete()
                .uri(ACCOUNT_ACCESS_URL, materialId, accountId)
                .headers(headers -> headers.addAll(buildMemberHeaders(currentAccountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> retrieveMaterial(String accountId, String materialId) {
        return restTestClient.get()
                .uri(MATERIAL_URL, materialId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
