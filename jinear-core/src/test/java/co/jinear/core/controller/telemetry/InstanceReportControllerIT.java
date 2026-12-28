package co.jinear.core.controller.telemetry;

import co.jinear.core.config.properties.TelemetryProperties;
import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.enumtype.media.MediaFileProviderType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.request.telemetry.InstanceReportRequest;
import co.jinear.core.model.request.telemetry.InstanceUsageReportRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/base_workspace_revert.sql"})
class InstanceReportControllerIT extends BaseIT {

    private static final String INSTANCE_REPORT_URL = "/v1/instance-report";
    private static final String INSTANCE_ID = "0d7c7a4e-3b1f-4c2a-9e55-6f1b2a3c4d5e";
    private static final String RECEIVER_VERSION = "v0.1.7000";
    private static final String REPORTED_VERSION = "v0.1.5000";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TelemetryProperties telemetryProperties;

    @AfterEach
    void restoreTelemetryProperties() {
        telemetryProperties.setReceiverEnabled(Boolean.FALSE);
        telemetryProperties.setVersion("dev");
    }

    @Test
    void should_store_a_report_without_usage_and_answer_the_latest_version() {
        enableReceiver();
        InstanceReportRequest request = reportRequest(INSTANCE_ID, REPORTED_VERSION, null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("data").path("latestVersion").asString()).isEqualTo(RECEIVER_VERSION);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT version, usage_shared, mcp_enabled, accounts_bucket, enabled_instance_flags FROM instance_report WHERE instance_id = ?", INSTANCE_ID);
        assertThat(row.get("version")).isEqualTo(REPORTED_VERSION);
        assertThat(row.get("usage_shared")).isEqualTo(Boolean.FALSE);
        assertThat(row.get("mcp_enabled")).isNull();
        assertThat(row.get("accounts_bucket")).isNull();
        assertThat(row.get("enabled_instance_flags")).isNull();
    }

    @Test
    void should_store_a_report_with_usage() {
        enableReceiver();
        InstanceReportRequest request = reportRequest(INSTANCE_ID, REPORTED_VERSION, usageRequest());

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT usage_shared, storage_provider, enabled_instance_flags, mcp_enabled, oauth_enabled, push_notifications_enabled, mail_configured, management_enabled, accounts_bucket, workspaces_bucket, projects_bucket, tasks_created_last_30_days_bucket, java_version, postgres_version, os_arch FROM instance_report WHERE instance_id = ?", INSTANCE_ID);
        assertThat(row.get("usage_shared")).isEqualTo(Boolean.TRUE);
        assertThat(row.get("storage_provider")).isEqualTo("MINIO");
        assertThat(row.get("enabled_instance_flags")).isEqualTo("MCP_SERVER,REGISTER_WITH_MAIL");
        assertThat(row.get("mcp_enabled")).isEqualTo(Boolean.TRUE);
        assertThat(row.get("oauth_enabled")).isEqualTo(Boolean.FALSE);
        assertThat(row.get("push_notifications_enabled")).isEqualTo(Boolean.TRUE);
        assertThat(row.get("mail_configured")).isEqualTo(Boolean.FALSE);
        assertThat(row.get("management_enabled")).isEqualTo(Boolean.TRUE);
        assertThat(row.get("accounts_bucket")).isEqualTo("TWO_TO_FIVE");
        assertThat(row.get("workspaces_bucket")).isEqualTo("ONE");
        assertThat(row.get("projects_bucket")).isEqualTo("SIX_TO_TWENTY_FIVE");
        assertThat(row.get("tasks_created_last_30_days_bucket")).isEqualTo("ZERO");
        assertThat(row.get("java_version")).isEqualTo("25");
        assertThat(row.get("postgres_version")).isEqualTo("16");
        assertThat(row.get("os_arch")).isEqualTo("aarch64");
    }

    @Test
    void should_store_the_project_count_that_an_older_instance_sends_as_teams() {
        enableReceiver();
        String body = """
                {"instanceId": "%s", "version": "%s", "usage": {"storageProvider": "MINIO", "enabledInstanceFlags": [], "mcpEnabled": true,
                 "oauthEnabled": true, "pushNotificationsEnabled": true, "mailConfigured": true, "managementEnabled": true,
                 "accounts": "ONE", "workspaces": "ONE", "teams": "TWO_TO_FIVE", "tasksCreatedLast30Days": "ZERO"}}
                """.formatted(INSTANCE_ID, REPORTED_VERSION);

        HttpStatusCode status = restTestClient.post()
                .uri(INSTANCE_REPORT_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .returnResult()
                .getStatus();

        assertThat(status).isEqualTo(HttpStatus.OK);
        String projectsBucket = jdbcTemplate.queryForObject("SELECT projects_bucket FROM instance_report WHERE instance_id = ?", String.class, INSTANCE_ID);
        assertThat(projectsBucket).isEqualTo("TWO_TO_FIVE");
    }

    @Test
    void should_update_the_same_instance_row_on_a_second_report() {
        enableReceiver();
        post(reportRequest(INSTANCE_ID, REPORTED_VERSION, usageRequest()));
        InstanceReportRequest secondRequest = reportRequest(INSTANCE_ID, "v0.1.5001", null);

        EntityExchangeResult<JsonNode> result = post(secondRequest);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer reportCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_report WHERE instance_id = ?", Integer.class, INSTANCE_ID);
        Map<String, Object> row = jdbcTemplate.queryForMap("SELECT version, usage_shared, accounts_bucket FROM instance_report WHERE instance_id = ?", INSTANCE_ID);
        assertThat(reportCount).isEqualTo(1);
        assertThat(row.get("version")).isEqualTo("v0.1.5001");
        assertThat(row.get("usage_shared")).isEqualTo(Boolean.FALSE);
        assertThat(row.get("accounts_bucket")).isNull();
    }

    @Test
    void should_keep_the_highest_receiver_release_when_running_a_branch_build() {
        telemetryProperties.setReceiverEnabled(Boolean.TRUE);
        telemetryProperties.setVersion(RECEIVER_VERSION);
        post(reportRequest(INSTANCE_ID, REPORTED_VERSION, null));
        telemetryProperties.setVersion("ab5df1ab");

        EntityExchangeResult<JsonNode> result = post(reportRequest(INSTANCE_ID, REPORTED_VERSION, null));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("data").path("latestVersion").asString()).isEqualTo(RECEIVER_VERSION);
    }

    @Test
    void should_answer_not_found_when_the_receiver_is_disabled() {
        InstanceReportRequest request = reportRequest(INSTANCE_ID, REPORTED_VERSION, null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().path("errorCode").asString()).isEqualTo(NOT_FOUND_ERROR_CODE);
        Integer reportCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_report", Integer.class);
        assertThat(reportCount).isZero();
    }

    @Test
    void should_refuse_a_report_when_instance_id_is_not_a_uuid() {
        enableReceiver();
        InstanceReportRequest request = reportRequest("not-a-uuid", REPORTED_VERSION, null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_report_when_instance_id_uses_upper_case_letters() {
        enableReceiver();
        InstanceReportRequest request = reportRequest(INSTANCE_ID.toUpperCase(), REPORTED_VERSION, null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_report_when_instance_id_is_missing() {
        enableReceiver();
        InstanceReportRequest request = reportRequest(null, REPORTED_VERSION, null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_report_when_version_is_not_a_release() {
        enableReceiver();
        InstanceReportRequest request = reportRequest(INSTANCE_ID, "ab5df1ab", null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_report_when_version_is_blank() {
        enableReceiver();
        InstanceReportRequest request = reportRequest(INSTANCE_ID, "", null);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_report_when_usage_misses_a_required_field() {
        enableReceiver();
        InstanceUsageReportRequest usage = usageRequest();
        usage.setAccounts(null);
        InstanceReportRequest request = reportRequest(INSTANCE_ID, REPORTED_VERSION, usage);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        Integer reportCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_report", Integer.class);
        assertThat(reportCount).isZero();
    }

    @Test
    void should_refuse_a_report_when_usage_has_more_than_thirty_two_flags() {
        enableReceiver();
        InstanceUsageReportRequest usage = usageRequest();
        usage.setEnabledInstanceFlags(Collections.nCopies(33, InstanceFlagType.MCP_SERVER));
        InstanceReportRequest request = reportRequest(INSTANCE_ID, REPORTED_VERSION, usage);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_a_report_when_usage_java_version_is_longer_than_thirty_two_characters() {
        enableReceiver();
        InstanceUsageReportRequest usage = usageRequest();
        usage.setJavaVersion("1".repeat(33));
        InstanceReportRequest request = reportRequest(INSTANCE_ID, REPORTED_VERSION, usage);

        EntityExchangeResult<JsonNode> result = post(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private void enableReceiver() {
        telemetryProperties.setReceiverEnabled(Boolean.TRUE);
        telemetryProperties.setVersion(RECEIVER_VERSION);
    }

    private EntityExchangeResult<JsonNode> post(Object body) {
        return restTestClient.post()
                .uri(INSTANCE_REPORT_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(body)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }

    private InstanceReportRequest reportRequest(String instanceId, String version, InstanceUsageReportRequest usage) {
        InstanceReportRequest request = new InstanceReportRequest();
        request.setInstanceId(instanceId);
        request.setVersion(version);
        request.setUsage(usage);
        return request;
    }

    private InstanceUsageReportRequest usageRequest() {
        InstanceUsageReportRequest usage = new InstanceUsageReportRequest();
        usage.setStorageProvider(MediaFileProviderType.MINIO);
        usage.setEnabledInstanceFlags(List.of(InstanceFlagType.REGISTER_WITH_MAIL, InstanceFlagType.MCP_SERVER));
        usage.setMcpEnabled(Boolean.TRUE);
        usage.setOauthEnabled(Boolean.FALSE);
        usage.setPushNotificationsEnabled(Boolean.TRUE);
        usage.setMailConfigured(Boolean.FALSE);
        usage.setManagementEnabled(Boolean.TRUE);
        usage.setAccounts(SizeBucket.TWO_TO_FIVE);
        usage.setWorkspaces(SizeBucket.ONE);
        usage.setProjects(SizeBucket.SIX_TO_TWENTY_FIVE);
        usage.setTasksCreatedLast30Days(SizeBucket.ZERO);
        usage.setJavaVersion("25");
        usage.setPostgresVersion("16");
        usage.setOsArch("aarch64");
        return usage;
    }
}
