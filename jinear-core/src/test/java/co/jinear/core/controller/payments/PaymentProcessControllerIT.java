package co.jinear.core.controller.payments;

import co.jinear.core.configuration.BaseIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/payment_subscription_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/payment_subscription_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class PaymentProcessControllerIT extends BaseIT {

    private static final String PROCESS_REFRESH_URL = "/v1/payments/process/refresh";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_refresh_payments_and_record_the_sync_date() {
        Instant before = Instant.now();

        EntityExchangeResult<JsonNode> result = post(buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<Timestamp> lastSyncDates = jdbcTemplate.queryForList("SELECT last_sync FROM payment_settings", Timestamp.class);
        assertThat(lastSyncDates).hasSize(1);
        assertThat(lastSyncDates.getFirst().toInstant()).isAfter(before.minus(Duration.ofSeconds(1)));
    }

    @Test
    void should_keep_one_settings_row_when_refreshed_twice() {
        post(buildMemberHeaders(MEMBER_ACCOUNT_ID));

        EntityExchangeResult<JsonNode> result = post(buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer settingsCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payment_settings", Integer.class);
        assertThat(settingsCount).isEqualTo(1);
    }

    @Test
    void should_keep_stored_subscriptions_when_the_processor_lists_no_purchases() {
        EntityExchangeResult<JsonNode> result = post(buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer subscriptionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM subscription WHERE subscription_id = 'it-subscription' AND passive_id IS NULL", Integer.class);
        assertThat(subscriptionCount).isEqualTo(1);
    }

    @Test
    void should_refuse_payment_refresh_without_session() {
        EntityExchangeResult<JsonNode> result = post(buildGuestHeaders());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        Integer settingsCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM payment_settings", Integer.class);
        assertThat(settingsCount).isZero();
    }

    private EntityExchangeResult<JsonNode> post(HttpHeaders requestHeaders) {
        return restTestClient.post()
                .uri(PROCESS_REFRESH_URL)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }
}
