package co.jinear.core.controller.notification;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationTargetType;
import co.jinear.core.model.request.notification.NotificationTargetInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/base_workspace_revert.sql"})
class NotificationTargetControllerIT extends BaseIT {

    private static final String TARGET_URL = "/v1/notification/target";
    private static final String TARGET_SQL = "select external_target_id, session_info_id, target_type, provider from notification_target where account_id = ? and passive_id is null";
    private static final String TARGET_COUNT_SQL = "select count(*) from notification_target where account_id = ?";
    private static final String PUSH_PERMISSION_SQL = "select push_notification from account_communication_permission where account_id = ?";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String MEMBER_SESSION_ID = "session-of-it-account-member";
    private static final String PUSH_TOKEN = "ExponentPushToken[it-member-device]";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_register_push_target_for_the_current_session_and_allow_push_notifications() {
        NotificationTargetInitializeRequest request = buildRequest(PUSH_TOKEN);

        EntityExchangeResult<BaseResponse> result = initializeTarget(request);
        Map<String, Object> target = jdbcTemplate.queryForMap(TARGET_SQL, MEMBER_ACCOUNT_ID);
        Boolean pushPermission = jdbcTemplate.queryForObject(PUSH_PERMISSION_SQL, Boolean.class, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(target.get("external_target_id")).isEqualTo(PUSH_TOKEN);
        assertThat(target.get("session_info_id")).isEqualTo(MEMBER_SESSION_ID);
        assertThat(((Number) target.get("target_type")).intValue()).isEqualTo(NotificationTargetType.WEBVIEW.getValue());
        assertThat(((Number) target.get("provider")).intValue()).isEqualTo(NotificationProviderType.EXPO.getValue());
        assertThat(pushPermission).isTrue();
    }

    @Test
    void should_not_duplicate_target_when_same_token_is_registered_again_in_the_session() {
        NotificationTargetInitializeRequest request = buildRequest(PUSH_TOKEN);

        EntityExchangeResult<BaseResponse> firstResult = initializeTarget(request);
        EntityExchangeResult<BaseResponse> secondResult = initializeTarget(request);
        Long targetCount = jdbcTemplate.queryForObject(TARGET_COUNT_SQL, Long.class, MEMBER_ACCOUNT_ID);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(secondResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(targetCount).isEqualTo(1L);
    }

    @Test
    void should_refuse_target_when_provider_type_is_missing() {
        NotificationTargetInitializeRequest request = buildRequest(PUSH_TOKEN);
        request.setProviderType(null);

        EntityExchangeResult<BaseResponse> result = initializeTarget(request);
        Long targetCount = jdbcTemplate.queryForObject(TARGET_COUNT_SQL, Long.class, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(targetCount).isZero();
    }

    @Test
    void should_refuse_target_when_external_target_id_is_blank() {
        NotificationTargetInitializeRequest request = buildRequest(" ");

        EntityExchangeResult<BaseResponse> result = initializeTarget(request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_target_without_session() {
        NotificationTargetInitializeRequest request = buildRequest(PUSH_TOKEN);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TARGET_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private NotificationTargetInitializeRequest buildRequest(String externalTargetId) {
        NotificationTargetInitializeRequest request = new NotificationTargetInitializeRequest();
        request.setExternalTargetId(externalTargetId);
        request.setTargetType(NotificationTargetType.WEBVIEW);
        request.setProviderType(NotificationProviderType.EXPO);
        return request;
    }

    private EntityExchangeResult<BaseResponse> initializeTarget(NotificationTargetInitializeRequest request) {
        return restTestClient.post()
                .uri(TARGET_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }
}
