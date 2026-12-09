package co.jinear.core.controller.management;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.management.InstanceFlagOperationRequest;
import co.jinear.core.model.response.management.InstanceFlagListingResponse;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/admin_account_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/admin_instance_flag_revert.sql", "classpath:sql/admin_account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AdminInstanceFlagOperationControllerIT extends BaseIT {

    private static final String FLAG_OPERATION_URL = "/v1/admin/instance-flag/operation";
    private static final String FLAG_LIST_URL = "/v1/instance-flag/list";
    private static final String ADMIN_ACCOUNT_ID = "it-account-admin";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String VALIDATION_FAIL_ERROR_CODE = "99997";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_enable_a_flag_and_show_it_in_the_public_flag_list_for_admin() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.MCP_SERVER, Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String storedValue = jdbcTemplate.queryForObject("SELECT flag_value FROM instance_flag WHERE flag_type = ?", String.class, InstanceFlagType.MCP_SERVER.getValue());
        assertThat(storedValue).isEqualTo("true");
        Map<InstanceFlagType, Object> flags = retrieveFlags();
        assertThat(flags).containsEntry(InstanceFlagType.MCP_SERVER, Boolean.TRUE);
        assertThat(flags).containsEntry(InstanceFlagType.REGISTER_WITH_MAIL, Boolean.TRUE);
    }

    @Test
    void should_disable_a_flag_for_admin() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.REGISTER_WITH_MAIL, Boolean.FALSE);

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<InstanceFlagType, Object> flags = retrieveFlags();
        assertThat(flags).containsEntry(InstanceFlagType.REGISTER_WITH_MAIL, Boolean.FALSE);
    }

    @Test
    void should_keep_the_flag_value_when_the_same_value_is_set_again() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.FORGOT_PASSWORD, Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer flagCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_flag WHERE flag_type = ?", Integer.class, InstanceFlagType.FORGOT_PASSWORD.getValue());
        assertThat(flagCount).isEqualTo(1);
        Map<InstanceFlagType, Object> flags = retrieveFlags();
        assertThat(flags).containsEntry(InstanceFlagType.FORGOT_PASSWORD, Boolean.TRUE);
    }

    @Test
    void should_refuse_a_flag_value_of_the_wrong_type() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.MCP_SERVER, "yes");

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(VALIDATION_FAIL_ERROR_CODE);
        String storedValue = jdbcTemplate.queryForObject("SELECT flag_value FROM instance_flag WHERE flag_type = ?", String.class, InstanceFlagType.MCP_SERVER.getValue());
        assertThat(storedValue).isEqualTo("false");
    }

    @Test
    void should_refuse_a_missing_flag_value() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.MCP_SERVER, null);

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_missing_flag_type() {
        InstanceFlagOperationRequest request = operationRequest(null, Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Disabled("JIN-633")
    @Test
    void should_refuse_an_unknown_flag_type() {
        Map<String, Object> request = Map.of("instanceFlagType", "NO_SUCH_FLAG", "value", Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = post(buildAdminHeaders(ADMIN_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_setting_a_flag_for_non_admin() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.MCP_SERVER, Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = post(buildMemberHeaders(OWNER_ACCOUNT_ID), request);

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        String storedValue = jdbcTemplate.queryForObject("SELECT flag_value FROM instance_flag WHERE flag_type = ?", String.class, InstanceFlagType.MCP_SERVER.getValue());
        assertThat(storedValue).isEqualTo("false");
    }

    @Test
    void should_refuse_setting_a_flag_without_session() {
        InstanceFlagOperationRequest request = operationRequest(InstanceFlagType.MCP_SERVER, Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = post(buildGuestHeaders(), request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private Map<InstanceFlagType, Object> retrieveFlags() {
        EntityExchangeResult<InstanceFlagListingResponse> listResult = restTestClient.get()
                .uri(FLAG_LIST_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(InstanceFlagListingResponse.class)
                .returnResult();
        return listResult.getResponseBody().getInstanceFlagTypeObjectMap();
    }

    private EntityExchangeResult<JsonNode> post(HttpHeaders requestHeaders, Object body) {
        return restTestClient.post()
                .uri(FLAG_OPERATION_URL)
                .headers(headers -> headers.addAll(requestHeaders))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private InstanceFlagOperationRequest operationRequest(InstanceFlagType instanceFlagType, Object value) {
        InstanceFlagOperationRequest request = new InstanceFlagOperationRequest();
        request.setInstanceFlagType(instanceFlagType);
        request.setValue(value);
        return request;
    }
}
