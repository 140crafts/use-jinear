package co.jinear.core.controller.reminder;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.system.JwtHelper;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_reminder_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_reminder_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class ReminderProcessControllerIT extends BaseIT {

    private static final String PROCESS_UPCOMING_URL = "/v1/reminder/process/upcoming";
    private static final String USER_AGENT = "reminder-cron-test";
    private static final String ADMIN_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final int PENDING_STATUS = 0;
    private static final int FAILED_STATUS = -2;

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtHelper jwtHelper;

    @Test
    void should_complete_due_job_and_schedule_next_job_of_repeating_reminder() {
        EntityExchangeResult<BaseResponse> result = processUpcoming(buildServiceHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer completedStatus = statusOfJob("it-reminder-job-daily");
        assertThat(completedStatus).isEqualTo(1);
        List<Map<String, Object>> pendingJobs = jdbcTemplate.queryForList("SELECT reminder_job_id FROM reminder_job WHERE reminder_id = 'it-reminder-daily' AND status = 0 AND passive_id IS NULL");
        assertThat(pendingJobs).hasSize(1);
        Integer futureJobCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reminder_job WHERE reminder_id = 'it-reminder-daily' AND status = 0 AND \"date\" > CURRENT_TIMESTAMP", Integer.class);
        assertThat(futureJobCount).isEqualTo(1);
        String reminderPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM reminder WHERE reminder_id = 'it-reminder-daily'", String.class);
        assertThat(reminderPassiveId).isNull();
    }

    @Test
    void should_passivize_reminder_that_does_not_repeat_after_its_job_is_processed() {
        EntityExchangeResult<BaseResponse> result = processUpcoming(buildServiceHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer jobStatus = statusOfJob("it-reminder-job-once");
        assertThat(jobStatus).isNotEqualTo(PENDING_STATUS);
        String reminderPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM reminder WHERE reminder_id = 'it-reminder-once'", String.class);
        assertThat(reminderPassiveId).isNotNull();
        String taskReminderPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM task_reminder WHERE task_reminder_id = 'it-task-reminder-once'", String.class);
        assertThat(taskReminderPassiveId).isEqualTo(reminderPassiveId);
    }

    @Test
    void should_mark_job_as_failed_when_its_task_reminder_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = processUpcoming(buildServiceHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer jobStatus = statusOfJob("it-reminder-job-orphan");
        assertThat(jobStatus).isEqualTo(FAILED_STATUS);
    }

    @Test
    void should_keep_job_pending_when_it_is_later_than_the_reminder_interval() {
        EntityExchangeResult<BaseResponse> result = processUpcoming(buildServiceHeaders(ADMIN_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer jobStatus = statusOfJob("it-reminder-job-far");
        assertThat(jobStatus).isEqualTo(PENDING_STATUS);
    }

    @Test
    @Disabled("JIN-633")
    void should_refuse_processing_when_account_has_no_service_authority() {
        EntityExchangeResult<BaseResponse> result = processUpcoming(buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        Integer jobStatus = statusOfJob("it-reminder-job-once");
        assertThat(jobStatus).isEqualTo(PENDING_STATUS);
    }

    @Test
    void should_refuse_processing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(PROCESS_UPCOMING_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<BaseResponse> processUpcoming(HttpHeaders authenticationHeaders) {
        return restTestClient.get()
                .uri(PROCESS_UPCOMING_URL)
                .headers(headers -> headers.addAll(authenticationHeaders))
                .header(HttpHeaders.USER_AGENT, USER_AGENT)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private Integer statusOfJob(String reminderJobId) {
        return jdbcTemplate.queryForObject("SELECT status FROM reminder_job WHERE reminder_job_id = ?", Integer.class, reminderJobId);
    }

    private HttpHeaders buildServiceHeaders(String accountId) {
        List<GrantedAuthority> authorities = new ArrayList<>(RoleType.USER.getGrantedAuthorities());
        authorities.addAll(RoleType.SERVICE.getGrantedAuthorities());
        AuthResponseVo authResponseVo = new AuthResponseVo(accountId, LocaleType.EN, authorities);
        String token = jwtHelper.generateToken(authResponseVo, "session-of-" + accountId);
        HttpHeaders headers = buildGuestHeaders();
        headers.add(HttpHeaders.COOKIE, JwtHelper.JWT_COOKIE + "=" + token);
        return headers;
    }
}
