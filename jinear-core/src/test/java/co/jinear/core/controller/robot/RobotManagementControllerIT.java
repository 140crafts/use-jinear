package co.jinear.core.controller.robot;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.robot.RobotType;
import co.jinear.core.model.request.robot.RobotInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class RobotManagementControllerIT extends BaseIT {

    private static final String ROBOT_MANAGEMENT_URL = "/v1/robot-management";
    private static final String REGENERATE_TOKEN_URL = "/v1/robot-management/regenerate-token/{robotId}";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String ROBOT_COUNT_SQL = "SELECT COUNT(*) FROM robot WHERE workspace_id = ?";
    private static final String INSERT_ROBOT_SQL = "INSERT INTO robot (robot_id, workspace_id, robot_name, hashed_token, robot_type, idate) VALUES (?, ?, 'IT Robot', ?, 0, CURRENT_TIMESTAMP)";
    private static final String ROBOT_ID = "it-robot";
    private static final String SEEDED_HASHED_TOKEN = "it-robot-hashed-token";
    private static final String HASHED_TOKEN_SQL = "SELECT hashed_token FROM robot WHERE robot_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_refuse_robot_initialization_for_member_without_admin_role() {
        EntityExchangeResult<BaseResponse> result = initializeRobot(MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(countRobots()).isZero();
    }

    @Test
    void should_refuse_robot_initialization_for_account_outside_workspace() {
        EntityExchangeResult<BaseResponse> result = initializeRobot(OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(countRobots()).isZero();
    }

    @Test
    void should_refuse_token_regeneration_for_member_without_admin_role() {
        insertRobot();

        EntityExchangeResult<BaseResponse> result = regenerateToken(ROBOT_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveHashedToken()).isEqualTo(SEEDED_HASHED_TOKEN);
    }

    @Test
    void should_refuse_token_regeneration_for_account_outside_workspace() {
        insertRobot();

        EntityExchangeResult<BaseResponse> result = regenerateToken(ROBOT_ID, OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        assertThat(retrieveHashedToken()).isEqualTo(SEEDED_HASHED_TOKEN);
    }

    private void insertRobot() {
        jdbcTemplate.update(INSERT_ROBOT_SQL, ROBOT_ID, WORKSPACE_ID, SEEDED_HASHED_TOKEN);
    }

    private EntityExchangeResult<BaseResponse> initializeRobot(String accountId) {
        return restTestClient.post()
                .uri(ROBOT_MANAGEMENT_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(buildInitializeRequest())
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> regenerateToken(String robotId, String accountId) {
        return restTestClient.post()
                .uri(REGENERATE_TOKEN_URL, robotId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private RobotInitializeRequest buildInitializeRequest() {
        RobotInitializeRequest request = new RobotInitializeRequest();
        request.setName("Deploy bot");
        request.setWorkspaceId(WORKSPACE_ID);
        request.setRobotType(RobotType.MESSAGE);
        return request;
    }

    private Integer countRobots() {
        return jdbcTemplate.queryForObject(ROBOT_COUNT_SQL, Integer.class, WORKSPACE_ID);
    }

    private String retrieveHashedToken() {
        return jdbcTemplate.queryForObject(HASHED_TOKEN_SQL, String.class, ROBOT_ID);
    }
}
