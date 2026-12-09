package co.jinear.core.controller.management;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.config.properties.TelemetryProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/admin_account_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/admin_instance_info_revert.sql", "classpath:sql/admin_account_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class AdminInstanceInfoControllerIT extends BaseIT {

    private static final String INSTANCE_INFO_URL = "/v1/admin/instance-info";
    private static final String ADMIN_ACCOUNT_ID = "it-account-admin";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String INSTANCE_INFO_ID = "it-instance-info";
    private static final String TELEMETRY_INSTANCE_ID = "0d7c7a4e-3b1f-4c2a-9e55-6f1b2a3c4d5e";

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TelemetryProperties telemetryProperties;

    @AfterEach
    void restoreTelemetryProperties() {
        telemetryProperties.setVersion("dev");
        telemetryProperties.setUpdateCheckEnabled(Boolean.FALSE);
        telemetryProperties.setUsageReportEnabled(Boolean.FALSE);
        telemetryProperties.setDoNotTrack("");
    }

    @Test
    void should_initialize_instance_info_when_none_exists_for_admin() {
        EntityExchangeResult<JsonNode> result = get(buildAdminHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode status = result.getResponseBody().path("data");
        assertThat(status.path("version").asString()).isEqualTo("dev");
        assertThat(status.path("latestVersion").isMissingNode()).isTrue();
        assertThat(status.path("updateAvailable").asBoolean()).isFalse();
        assertThat(status.path("updateCheckEnabled").asBoolean()).isFalse();
        assertThat(status.path("usageReportEnabled").asBoolean()).isFalse();
        Integer infoCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_info", Integer.class);
        assertThat(infoCount).isEqualTo(1);
    }

    @Test
    void should_retrieve_stored_instance_info_for_admin() {
        insertStoredInstanceInfo();
        telemetryProperties.setVersion("v0.1.1");

        EntityExchangeResult<JsonNode> result = get(buildAdminHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        JsonNode status = result.getResponseBody().path("data");
        assertThat(status.path("version").asString()).isEqualTo("v0.1.1");
        assertThat(status.path("latestVersion").asString()).isEqualTo("v9.9.9");
        assertThat(status.path("updateAvailable").asBoolean()).isTrue();
        assertThat(status.path("lastCheckDate").isMissingNode()).isFalse();
        Integer infoCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_info", Integer.class);
        assertThat(infoCount).isEqualTo(1);
    }

    @Test
    void should_report_no_update_when_running_the_latest_known_version() {
        insertStoredInstanceInfo();
        telemetryProperties.setVersion("v9.9.9");

        EntityExchangeResult<JsonNode> result = get(buildAdminHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("data").path("updateAvailable").asBoolean()).isFalse();
    }

    @Test
    void should_report_enabled_telemetry_tiers() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.TRUE);
        telemetryProperties.setUsageReportEnabled(Boolean.TRUE);

        EntityExchangeResult<JsonNode> result = get(buildAdminHeaders(ADMIN_ACCOUNT_ID));

        JsonNode status = result.getResponseBody().path("data");
        assertThat(status.path("updateCheckEnabled").asBoolean()).isTrue();
        assertThat(status.path("usageReportEnabled").asBoolean()).isTrue();
    }

    @Test
    void should_report_disabled_telemetry_tiers_when_do_not_track_is_requested() {
        telemetryProperties.setUpdateCheckEnabled(Boolean.TRUE);
        telemetryProperties.setUsageReportEnabled(Boolean.TRUE);
        telemetryProperties.setDoNotTrack("1");

        EntityExchangeResult<JsonNode> result = get(buildAdminHeaders(ADMIN_ACCOUNT_ID));

        JsonNode status = result.getResponseBody().path("data");
        assertThat(status.path("updateCheckEnabled").asBoolean()).isFalse();
        assertThat(status.path("usageReportEnabled").asBoolean()).isFalse();
    }

    @Test
    void should_refuse_instance_info_for_non_admin() {
        EntityExchangeResult<JsonNode> result = get(buildMemberHeaders(OWNER_ACCOUNT_ID));

        assertThat(result.getStatus()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
        Integer infoCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM instance_info", Integer.class);
        assertThat(infoCount).isZero();
    }

    @Test
    void should_refuse_instance_info_without_session() {
        EntityExchangeResult<JsonNode> result = get(buildGuestHeaders());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private void insertStoredInstanceInfo() {
        jdbcTemplate.update("INSERT INTO instance_info (instance_info_id, telemetry_instance_id, latest_known_version, last_check_date, idate) VALUES (?, ?, ?, TIMESTAMP '2026-01-01 10:00:00', TIMESTAMP '2026-01-01 09:00:00')",
                INSTANCE_INFO_ID, TELEMETRY_INSTANCE_ID, "v9.9.9");
    }

    private EntityExchangeResult<JsonNode> get(HttpHeaders requestHeaders) {
        return restTestClient.get()
                .uri(INSTANCE_INFO_URL)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }
}
