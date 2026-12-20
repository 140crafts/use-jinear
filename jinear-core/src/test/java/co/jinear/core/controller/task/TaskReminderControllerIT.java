package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.request.reminder.TaskReminderInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.reminder.ReminderJobResponse;
import co.jinear.core.model.response.reminder.ReminderResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_reminder_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_reminder_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskReminderControllerIT extends BaseIT {

    private static final String TASK_REMINDER_BASE_URL = "/v1/task/reminder";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String TASK_ID = "it-reminder-task";
    private static final String TASK_WITH_REMINDER_ID = "it-reminder-task-existing";
    private static final String TASK_WITHOUT_DATES_ID = "it-reminder-task-bare";
    private static final String OUTSIDER_TASK_ID = "it-reminder-task-outsider";
    private static final String EXISTING_TASK_REMINDER_ID = "it-task-reminder-existing";
    private static final String DELETED_TASK_REMINDER_ID = "it-task-reminder-deleted";
    private static final String OUTSIDER_TASK_REMINDER_ID = "it-task-reminder-outsider";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_create_assigned_date_and_due_date_reminders_of_task() {
        TaskReminderInitializeRequest request = request(TASK_ID);
        request.setBeforeAssignedDate(true);
        request.setBeforeDueDate(true);

        EntityExchangeResult<ReminderResponse> result = postReminder(request, OWNER_ACCOUNT_ID, ReminderResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<ReminderDto> reminders = result.getResponseBody().getReminders();
        assertThat(reminders)
                .extracting(ReminderDto::getRelatedObjectId, ReminderDto::getOwnerId, ReminderDto::getType, ReminderDto::getRepeatType)
                .containsOnly(tuple(TASK_ID, OWNER_ACCOUNT_ID, ReminderType.TASK, RepeatType.NONE));
        assertThat(reminders).hasSize(2);
        List<Integer> persistedTypes = jdbcTemplate.queryForList("SELECT task_reminder_type FROM task_reminder WHERE task_id = ? AND passive_id IS NULL ORDER BY task_reminder_type", Integer.class, TASK_ID);
        assertThat(persistedTypes).containsExactly(0, 1);
        Integer pendingJobCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reminder_job j JOIN task_reminder t ON t.reminder_id = j.reminder_id WHERE t.task_id = ? AND j.status = 0", Integer.class, TASK_ID);
        assertThat(pendingJobCount).isEqualTo(2);
        List<String> reminderIds = reminders.stream().map(ReminderDto::getReminderId).toList();
        List<String> reminderIdsOfActivities = jdbcTemplate.queryForList("SELECT related_object_id FROM workspace_activity WHERE task_id = ? AND activity_type = 'TASK_REMINDER_INITIALIZED' AND performed_by = ? AND performed_by_session_id = ?", String.class, TASK_ID, OWNER_ACCOUNT_ID, "session-of-" + OWNER_ACCOUNT_ID);
        assertThat(reminderIdsOfActivities).containsExactlyInAnyOrderElementsOf(reminderIds);
    }

    @Test
    void should_create_repeating_reminder_on_specific_date() {
        ZonedDateTime remindDate = ZonedDateTime.now().plusDays(2);
        ZonedDateTime repeatEnd = ZonedDateTime.now().plusDays(30);
        TaskReminderInitializeRequest request = request(TASK_WITHOUT_DATES_ID);
        request.setSpecificRemindDate(remindDate);
        request.setSpecificRemindDateRepeatType(RepeatType.WEEKLY);
        request.setSpecificRemindRepeatEnd(repeatEnd);

        EntityExchangeResult<ReminderResponse> result = postReminder(request, MEMBER_ACCOUNT_ID, ReminderResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        ReminderDto reminderDto = result.getResponseBody().getReminders().getFirst();
        assertThat(reminderDto.getRepeatType()).isEqualTo(RepeatType.WEEKLY);
        assertThat(reminderDto.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        Integer persistedRepeatType = jdbcTemplate.queryForObject("SELECT repeat_type FROM reminder WHERE reminder_id = ?", Integer.class, reminderDto.getReminderId());
        assertThat(persistedRepeatType).isEqualTo(RepeatType.WEEKLY.getValue());
        Integer persistedTaskReminderType = jdbcTemplate.queryForObject("SELECT task_reminder_type FROM task_reminder WHERE reminder_id = ?", Integer.class, reminderDto.getReminderId());
        assertThat(persistedTaskReminderType).isEqualTo(2);
    }

    @Test
    void should_refuse_due_date_reminder_when_task_already_has_one() {
        TaskReminderInitializeRequest request = request(TASK_WITH_REMINDER_ID);
        request.setBeforeDueDate(true);

        EntityExchangeResult<BaseResponse> result = postReminder(request, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        Integer activeReminderCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM task_reminder WHERE task_id = ? AND passive_id IS NULL", Integer.class, TASK_WITH_REMINDER_ID);
        assertThat(activeReminderCount).isEqualTo(1);
    }

    @Test
    void should_refuse_due_date_reminder_when_task_has_no_due_date() {
        TaskReminderInitializeRequest request = request(TASK_WITHOUT_DATES_ID);
        request.setBeforeDueDate(true);

        EntityExchangeResult<BaseResponse> result = postReminder(request, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void should_refuse_reminder_when_no_reminder_is_asked() {
        TaskReminderInitializeRequest request = request(TASK_ID);

        EntityExchangeResult<BaseResponse> result = postReminder(request, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void should_refuse_reminder_when_specific_date_is_in_the_past() {
        TaskReminderInitializeRequest request = request(TASK_ID);
        request.setSpecificRemindDate(ZonedDateTime.now().minusDays(1));

        EntityExchangeResult<BaseResponse> result = postReminder(request, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_reminder_when_task_id_is_missing() {
        TaskReminderInitializeRequest request = new TaskReminderInitializeRequest();
        request.setBeforeDueDate(true);

        EntityExchangeResult<BaseResponse> result = postReminder(request, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_reminder_when_account_is_not_in_workspace() {
        TaskReminderInitializeRequest request = request(TASK_ID);
        request.setBeforeDueDate(true);

        EntityExchangeResult<BaseResponse> result = postReminder(request, OUTSIDER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_reminder_on_task_of_another_workspace() {
        TaskReminderInitializeRequest request = request(OUTSIDER_TASK_ID);
        request.setSpecificRemindDate(ZonedDateTime.now().plusDays(1));

        EntityExchangeResult<BaseResponse> result = postReminder(request, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_reminder_without_session() {
        TaskReminderInitializeRequest request = request(TASK_ID);
        request.setBeforeDueDate(true);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TASK_REMINDER_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_delete_reminder_and_cancel_its_jobs() {
        EntityExchangeResult<BaseResponse> result = deleteReminder(EXISTING_TASK_REMINDER_ID, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        String taskReminderPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM task_reminder WHERE task_reminder_id = ?", String.class, EXISTING_TASK_REMINDER_ID);
        assertThat(taskReminderPassiveId).isNotNull();
        String reminderPassiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM reminder WHERE reminder_id = 'it-reminder-existing'", String.class);
        assertThat(reminderPassiveId).isEqualTo(taskReminderPassiveId);
        Integer pendingJobCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reminder_job WHERE reminder_id = 'it-reminder-existing' AND status = 0", Integer.class);
        assertThat(pendingJobCount).isZero();
        List<String> reminderIdsOfActivities = jdbcTemplate.queryForList("SELECT related_object_id FROM workspace_activity WHERE task_id = ? AND activity_type = 'TASK_REMINDER_REMOVED' AND performed_by = ?", String.class, TASK_WITH_REMINDER_ID, MEMBER_ACCOUNT_ID);
        assertThat(reminderIdsOfActivities).containsExactly("it-reminder-existing");
    }

    @Test
    void should_return_not_found_when_deleting_reminder_twice() {
        deleteReminder(EXISTING_TASK_REMINDER_ID, OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = deleteReminder(EXISTING_TASK_REMINDER_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_return_not_found_when_deleting_reminder_that_was_deleted_before() {
        EntityExchangeResult<BaseResponse> result = deleteReminder(DELETED_TASK_REMINDER_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_deleting_reminder_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = deleteReminder(EXISTING_TASK_REMINDER_ID, OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        String passiveId = jdbcTemplate.queryForObject("SELECT passive_id FROM task_reminder WHERE task_reminder_id = ?", String.class, EXISTING_TASK_REMINDER_ID);
        assertThat(passiveId).isNull();
    }

    @Test
    void should_refuse_deleting_reminder_of_another_workspace() {
        EntityExchangeResult<BaseResponse> result = deleteReminder(OUTSIDER_TASK_REMINDER_ID, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_deleting_reminder_without_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(TASK_REMINDER_BASE_URL + "/{taskReminderId}", EXISTING_TASK_REMINDER_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_earliest_pending_job_of_reminder() {
        EntityExchangeResult<ReminderJobResponse> result = retrieveNextJob(EXISTING_TASK_REMINDER_ID, MEMBER_ACCOUNT_ID, ReminderJobResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getReminderJobDto().getReminderJobId()).isEqualTo("it-reminder-job-existing-sooner");
    }

    @Test
    void should_return_not_found_when_reminder_has_no_pending_job() {
        deleteReminder(EXISTING_TASK_REMINDER_ID, OWNER_ACCOUNT_ID);

        EntityExchangeResult<BaseResponse> result = retrieveNextJob("it-task-reminder-existing", OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_return_not_found_when_retrieving_next_job_of_unknown_reminder() {
        EntityExchangeResult<BaseResponse> result = retrieveNextJob("it-task-reminder-unknown", OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_next_job_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = retrieveNextJob(EXISTING_TASK_REMINDER_ID, OUTSIDER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_next_job_retrieval_of_reminder_of_another_workspace() {
        EntityExchangeResult<BaseResponse> result = retrieveNextJob(OUTSIDER_TASK_REMINDER_ID, OWNER_ACCOUNT_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_next_job_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TASK_REMINDER_BASE_URL + "/job/{taskReminderId}/next", EXISTING_TASK_REMINDER_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private TaskReminderInitializeRequest request(String taskId) {
        TaskReminderInitializeRequest request = new TaskReminderInitializeRequest();
        request.setTaskId(taskId);
        return request;
    }

    private <T> EntityExchangeResult<T> postReminder(TaskReminderInitializeRequest request, String accountId, Class<T> responseType) {
        return restTestClient.post()
                .uri(TASK_REMINDER_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> deleteReminder(String taskReminderId, String accountId) {
        return restTestClient.delete()
                .uri(TASK_REMINDER_BASE_URL + "/{taskReminderId}", taskReminderId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private <T> EntityExchangeResult<T> retrieveNextJob(String taskReminderId, String accountId, Class<T> responseType) {
        return restTestClient.get()
                .uri(TASK_REMINDER_BASE_URL + "/job/{taskReminderId}/next", taskReminderId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }
}
