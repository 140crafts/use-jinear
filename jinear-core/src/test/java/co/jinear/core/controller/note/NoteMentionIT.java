package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.note.NoteCrdtResultDto;
import co.jinear.core.model.request.richtext.AppendRichTextUpdateRequest;
import co.jinear.core.model.response.richtext.RichTextUpdatesResponse;
import co.jinear.core.service.mention.NoteMentionNotifyService;
import co.jinear.core.service.richtext.crdt.NoteCrdtEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql", "classpath:sql/note_add.sql", "classpath:sql/task_mention_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/note_revert.sql", "classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NoteMentionIT extends BaseIT {

    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MENTIONED_ACCOUNT_ID = "01mentionedteammember00000";
    private static final String MENTION = "<span data-type=\"mention\" data-account-id=\"" + MENTIONED_ACCOUNT_ID + "\">@mentioned</span>";
    private static final String ROOT_RICH_TEXT_ID = "it-rich-text-root";
    private static final String PRIVATE_RICH_TEXT_ID = "it-rich-text-private";
    private static final String DRAFT_NOTE_ID = "it-note-draft-owner";
    private static final String DRAFT_RICH_TEXT_ID = "it-rich-text-draft-owner";
    private static final String EMPTY_DOC_STATE = "AAA=";
    private static final int NOTIFIED = 0;
    private static final int NO_ACCESS = 1;
    private static final int PENDING = 2;
    private static final int NO_NEW_MENTION = 3;

    @Autowired
    private NoteMentionNotifyService noteMentionNotifyService;
    @Autowired
    private NoteCrdtEngine noteCrdtEngine;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_notify_only_after_the_note_has_no_edits_for_thirty_seconds() {
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask " + MENTION + "</p>");

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();
        List<Integer> statesWhileTyping = retrieveMentionStates();
        List<Map<String, Object>> notificationsWhileTyping = retrieveNotifications();
        notifyAfterThirtySecondsWithoutAnEdit(ROOT_RICH_TEXT_ID);
        notifyAfterThirtySecondsWithoutAnEdit(ROOT_RICH_TEXT_ID);

        List<Map<String, Object>> notifications = retrieveNotifications();
        assertThat(statesWhileTyping).containsExactly(PENDING);
        assertThat(notificationsWhileTyping).isEmpty();
        assertThat(retrieveMentionStates()).containsExactly(NOTIFIED);
        assertThat(notifications).hasSize(1);
        assertThat(notifications.getFirst())
                .containsEntry("title", "owner mentioned you in a note")
                .containsEntry("text", "Roadmap")
                .containsEntry("type", 26)
                .containsEntry("task_id", null);
        assertThat(notifications.getFirst().get("launch_url")).asString().contains("it-note-root");
    }

    @Test
    void should_not_notify_when_the_mention_is_removed_before_the_note_settles() {
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask " + MENTION + "</p>");
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask nobody</p>");

        notifyAfterThirtySecondsWithoutAnEdit(ROOT_RICH_TEXT_ID);

        assertThat(retrieveMentionStates()).containsExactly(NO_NEW_MENTION);
        assertThat(retrieveNotifications()).isEmpty();
    }

    @Test
    void should_notify_again_for_one_more_mention_but_not_for_a_moved_one() {
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask " + MENTION + "</p>");
        notifyAfterThirtySecondsWithoutAnEdit(ROOT_RICH_TEXT_ID);
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask</p>");
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask</p><p>" + MENTION + "</p>");
        notifyAfterThirtySecondsWithoutAnEdit(ROOT_RICH_TEXT_ID);
        List<Map<String, Object>> notificationsAfterMove = retrieveNotifications();
        saveNote(ROOT_RICH_TEXT_ID, "<p>Ask " + MENTION + "</p><p>" + MENTION + "</p>");
        notifyAfterThirtySecondsWithoutAnEdit(ROOT_RICH_TEXT_ID);

        assertThat(notificationsAfterMove).hasSize(1);
        assertThat(retrieveNotifications()).hasSize(2);
        assertThat(retrieveMentionStates()).containsExactlyInAnyOrder(NOTIFIED, NO_NEW_MENTION, NOTIFIED);
    }

    @Test
    void should_not_notify_a_member_who_cannot_open_the_notebook() {
        saveNote(PRIVATE_RICH_TEXT_ID, "<p>Ask " + MENTION + "</p>");

        notifyAfterThirtySecondsWithoutAnEdit(PRIVATE_RICH_TEXT_ID);

        assertThat(retrieveMentionStates()).containsExactly(NO_ACCESS);
        assertThat(retrieveNotifications()).isEmpty();
    }

    @Test
    void should_notify_for_a_draft_only_after_it_moves_to_a_notebook() {
        saveNote(DRAFT_RICH_TEXT_ID, "<p>Ask " + MENTION + "</p>");
        notifyAfterThirtySecondsWithoutAnEdit(DRAFT_RICH_TEXT_ID);
        List<Integer> statesAsDraft = retrieveMentionStates();
        List<Map<String, Object>> notificationsAsDraft = retrieveNotifications();

        moveDraftToTheWorkspaceNotebook();
        notifyAfterThirtySecondsWithoutAnEdit(DRAFT_RICH_TEXT_ID);

        assertThat(statesAsDraft).containsExactly(PENDING);
        assertThat(notificationsAsDraft).isEmpty();
        assertThat(retrieveMentionStates()).containsExactly(NOTIFIED);
        assertThat(retrieveNotifications()).hasSize(1);
    }

    private void saveNote(String richTextId, String html) {
        List<String> updates = restTestClient.get()
                .uri("/v1/rich-text/{richTextId}/updates?since=0", richTextId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RichTextUpdatesResponse.class)
                .returnResult()
                .getResponseBody()
                .getRichTextUpdatesDto()
                .getUpdates();
        List<String> states = Stream.concat(Stream.of(EMPTY_DOC_STATE), updates.stream()).toList();
        NoteCrdtResultDto edit = noteCrdtEngine.edit(states, html, "Roadmap");
        AppendRichTextUpdateRequest request = new AppendRichTextUpdateRequest();
        request.setUpdate(edit.getUpdate());
        request.setHtml(edit.getHtml());
        request.setTitle(edit.getTitle());
        restTestClient.post()
                .uri("/v1/rich-text/{richTextId}/updates", richTextId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus()
                .isCreated();
    }

    private void moveDraftToTheWorkspaceNotebook() {
        restTestClient.put()
                .uri("/v1/note/workspace/{workspaceId}/operation/{noteId}/change-notebook/{notebookId}", "it-workspace", DRAFT_NOTE_ID, "it-notebook")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectStatus()
                .isOk();
    }

    private void notifyAfterThirtySecondsWithoutAnEdit(String richTextId) {
        jdbcTemplate.update("UPDATE rich_text SET udate = DATEADD(SECOND, -40, CURRENT_TIMESTAMP) WHERE rich_text_id = ?", richTextId);
        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();
    }

    private List<Integer> retrieveMentionStates() {
        return jdbcTemplate.queryForList("SELECT notification_state FROM mention WHERE mentioned_account_id = ?", Integer.class, MENTIONED_ACCOUNT_ID);
    }

    private List<Map<String, Object>> retrieveNotifications() {
        return jdbcTemplate.queryForList("SELECT title, text, type, task_id, launch_url FROM notification_event WHERE account_id = ?", MENTIONED_ACCOUNT_ID);
    }
}
