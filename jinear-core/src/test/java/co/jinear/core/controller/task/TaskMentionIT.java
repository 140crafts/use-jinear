package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.TaskUpdateDescriptionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_add.sql", "classpath:sql/task_mention_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskMentionIT extends BaseIT {

    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String PROJECT_MEMBER_ACCOUNT_ID = "01mentionedprojectmember00";
    private static final String WORKSPACE_MEMBER_OUTSIDE_PROJECT_ACCOUNT_ID = "01mentionedoutsideproject0";
    private static final String TASK_ID = "it-task-first";
    private static final int NOTIFIED = 0;
    private static final int NO_ACCESS = 1;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_notify_a_project_member_mentioned_in_a_comment() {
        addComment("<p>Hi " + mentionOf(PROJECT_MEMBER_ACCOUNT_ID) + "</p>");

        List<Map<String, Object>> notifications = retrieveNotifications(PROJECT_MEMBER_ACCOUNT_ID);
        List<Integer> states = retrieveMentionStates(PROJECT_MEMBER_ACCOUNT_ID);
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst()).containsEntry("title", "owner mentioned you in a comment");
        assertThat(notifications.getFirst()).containsEntry("type", 25);
        assertThat(notifications.getFirst()).containsEntry("task_id", TASK_ID);
        assertThat(states).containsExactly(NOTIFIED);
    }

    @Test
    void should_save_but_not_notify_a_workspace_member_who_is_not_in_the_project() {
        addComment("<p>Hi " + mentionOf(WORKSPACE_MEMBER_OUTSIDE_PROJECT_ACCOUNT_ID) + "</p>");

        List<Map<String, Object>> notifications = retrieveNotifications(WORKSPACE_MEMBER_OUTSIDE_PROJECT_ACCOUNT_ID);
        List<Integer> states = retrieveMentionStates(WORKSPACE_MEMBER_OUTSIDE_PROJECT_ACCOUNT_ID);
        assertThat(notifications).isEmpty();
        assertThat(states).containsExactly(NO_ACCESS);
    }

    @Test
    void should_notify_again_only_when_a_description_edit_adds_a_mention() {
        dropUniqueConstraintThatOnlyTheTestDatabaseHas();
        String mention = mentionOf(PROJECT_MEMBER_ACCOUNT_ID);

        updateDescription("<p>Ask " + mention + "</p>");
        List<Map<String, Object>> afterFirstMention = retrieveNotifications(PROJECT_MEMBER_ACCOUNT_ID);
        updateDescription("<p>Ask, " + mention + "</p>");
        List<Map<String, Object>> afterCommaIsAdded = retrieveNotifications(PROJECT_MEMBER_ACCOUNT_ID);
        updateDescription("<p>Ask, " + mention + "</p><p>Then " + mention + "</p>");
        List<Map<String, Object>> afterSecondMention = retrieveNotifications(PROJECT_MEMBER_ACCOUNT_ID);

        assertThat(afterFirstMention).hasSize(1);
        assertThat(afterFirstMention.getFirst()).containsEntry("title", "owner mentioned you in a task description");
        assertThat(afterFirstMention.getFirst()).containsEntry("type", 24);
        assertThat(afterCommaIsAdded).hasSize(1);
        assertThat(afterSecondMention).hasSize(2);
    }

    @Test
    void should_notify_a_project_member_mentioned_in_the_description_of_a_new_task() {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId("it-workspace");
        request.setProjectId("it-project");
        request.setTitle("Plan the launch");
        request.setDescription("<p>With " + mentionOf(PROJECT_MEMBER_ACCOUNT_ID) + "</p>");

        HttpStatus status = HttpStatus.valueOf(restTestClient.post()
                .uri("/v1/task")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(String.class)
                .returnResult()
                .getStatus()
                .value());

        List<Map<String, Object>> notifications = retrieveNotifications(PROJECT_MEMBER_ACCOUNT_ID);
        assertThat(status).isEqualTo(HttpStatus.CREATED);
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst()).containsEntry("text", "[jit-" + retrieveTaskNumber("Plan the launch") + "] Plan the launch");
    }

    private void dropUniqueConstraintThatOnlyTheTestDatabaseHas() {
        List<String> constraintNames = jdbcTemplate.queryForList("""
                SELECT table_constraints.constraint_name
                FROM information_schema.table_constraints
                JOIN information_schema.constraint_column_usage ON constraint_column_usage.constraint_name = table_constraints.constraint_name
                WHERE table_constraints.table_name = 'rich_text'
                  AND table_constraints.constraint_type = 'UNIQUE'
                  AND constraint_column_usage.column_name = 'related_object_id'
                """, String.class);
        constraintNames.forEach(constraintName -> jdbcTemplate.execute("ALTER TABLE \"rich_text\" DROP CONSTRAINT \"" + constraintName + "\""));
    }

    private void addComment(String comment) {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId(TASK_ID);
        request.setComment(comment);
        restTestClient.post()
                .uri("/v1/task/comment")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus()
                .isCreated();
    }

    private void updateDescription(String description) {
        TaskUpdateDescriptionRequest request = new TaskUpdateDescriptionRequest();
        request.setDescription(description);
        restTestClient.put()
                .uri("/v1/task/update/{taskId}/description", TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus()
                .isOk();
    }

    private String mentionOf(String accountId) {
        return "<span data-type=\"mention\" data-account-id=\"" + accountId + "\">@name</span>";
    }

    private List<Map<String, Object>> retrieveNotifications(String accountId) {
        return jdbcTemplate.queryForList("SELECT title, text, type, task_id FROM notification_event WHERE account_id = ?", accountId);
    }

    private List<Integer> retrieveMentionStates(String accountId) {
        return jdbcTemplate.queryForList("SELECT notification_state FROM mention WHERE mentioned_account_id = ?", Integer.class, accountId);
    }

    private Integer retrieveTaskNumber(String title) {
        return jdbcTemplate.queryForObject("SELECT project_tag_no FROM task WHERE title = ?", Integer.class, title);
    }
}
