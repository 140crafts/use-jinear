package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.request.notetag.AssignNoteTagRequest;
import co.jinear.core.model.request.notetag.NoteTagInitializeRequest;
import co.jinear.core.model.request.notetag.NoteTagUpdateRequest;
import co.jinear.core.model.request.notetag.UpdateNoteTagAssignmentsRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notetag.NoteTagInitializeResponse;
import co.jinear.core.model.response.notetag.NoteTagListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql", "classpath:sql/note_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/note_revert.sql", "classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NoteTagControllerIT extends BaseIT {

    private static final String NOTE_TAG_BASE_URL = "/v1/note/tag";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PUBLIC_NOTEBOOK_ID = "it-notebook";
    private static final String PRIVATE_NOTEBOOK_ID = "it-notebook-private";
    private static final String ROOT_NOTE_ID = "it-note-root";
    private static final String CHILD_NOTE_ID = "it-note-child";
    private static final String URGENT_TAG_ID = "it-note-tag-urgent";
    private static final String LATER_TAG_ID = "it-note-tag-later";
    private static final String PRIVATE_TAG_ID = "it-note-tag-private";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String ACTIVE_TAG_IDS_OF_NOTE_SQL = "SELECT note_tag_id FROM note_tag_assignment WHERE note_id = ? AND passive_id IS NULL ORDER BY note_tag_id";
    private static final String NOTE_TAG_ACTIVITY_SQL = "SELECT workspace_id, project_id, notebook_id, note_id, performed_by, performed_by_session_id, old_state, new_state FROM workspace_activity WHERE related_object_id = ? AND activity_type = ?";
    private static final String NOTE_TAG_ACTIVITY_TYPES_SQL = "SELECT activity_type FROM workspace_activity WHERE related_object_id = ?";
    private static final String COUNT_ASSIGNMENTS_WITH_PASSIVE_ID_SQL = "SELECT COUNT(*) FROM note_tag_assignment WHERE passive_id IS NOT NULL AND note_tag_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_notebook_tags_newest_first() {
        EntityExchangeResult<NoteTagListingResponse> result = restTestClient.get()
                .uri(NOTE_TAG_BASE_URL + "/notebook/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NoteTagListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<NoteTagDto> noteTags = result.getResponseBody().getNoteTagDtoList();
        assertThat(noteTags)
                .extracting(NoteTagDto::getNoteTagId)
                .containsExactly(LATER_TAG_ID, URGENT_TAG_ID);
        assertThat(noteTags.getLast().getName()).isEqualTo("urgent");
        assertThat(noteTags.getLast().getColor()).isEqualTo("F76707");
        assertThat(noteTags.getLast().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_refuse_tag_listing_when_notebook_is_private_to_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTE_TAG_BASE_URL + "/notebook/{notebookId}", PRIVATE_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_tag_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTE_TAG_BASE_URL + "/notebook/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_create_note_tag_in_workspace_of_notebook() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setName("blocked");
        request.setColor("E03131");

        EntityExchangeResult<NoteTagInitializeResponse> createResult = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(NoteTagInitializeResponse.class)
                .returnResult();
        List<NoteTagDto> noteTags = listTags(MEMBER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID);

        assertThat(createResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        String noteTagId = createResult.getResponseBody().getNoteTagId();
        assertThat(noteTagId).isNotBlank();
        NoteTagDto created = noteTags.getFirst();
        assertThat(created.getNoteTagId()).isEqualTo(noteTagId);
        assertThat(created.getNotebookId()).isEqualTo(PUBLIC_NOTEBOOK_ID);
        assertThat(created.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(created.getName()).isEqualTo("blocked");
        assertThat(created.getColor()).isEqualTo("E03131");
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_TAG_ACTIVITY_SQL, noteTagId, "NOTE_TAG_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("note_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("new_state", "blocked");
    }

    @Test
    void should_refuse_tag_creation_when_name_is_blank() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setName("");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_tag_creation_when_notebook_is_private_to_another_account() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(PRIVATE_NOTEBOOK_ID);
        request.setName("sneaky");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_tag_creation_without_session() {
        NoteTagInitializeRequest request = new NoteTagInitializeRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setName("blocked");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_note_tag_name_and_color() {
        NoteTagUpdateRequest request = new NoteTagUpdateRequest();
        request.setNoteTagId(URGENT_TAG_ID);
        request.setName("critical");
        request.setColor("C92A2A");

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.put()
                .uri(NOTE_TAG_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        List<NoteTagDto> noteTags = listTags(MEMBER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID);

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        NoteTagDto updated = noteTags.getLast();
        assertThat(updated.getNoteTagId()).isEqualTo(URGENT_TAG_ID);
        assertThat(updated.getName()).isEqualTo("critical");
        assertThat(updated.getColor()).isEqualTo("C92A2A");
        List<String> activityTypes = jdbcTemplate.queryForList(NOTE_TAG_ACTIVITY_TYPES_SQL, String.class, URGENT_TAG_ID);
        assertThat(activityTypes).containsExactlyInAnyOrder("NOTE_TAG_NAME_CHANGED", "NOTE_TAG_COLOR_CHANGED");
        Map<String, Object> nameActivity = jdbcTemplate.queryForMap(NOTE_TAG_ACTIVITY_SQL, URGENT_TAG_ID, "NOTE_TAG_NAME_CHANGED");
        assertThat(nameActivity)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", "urgent")
                .containsEntry("new_state", "critical");
    }

    @Test
    void should_refuse_tag_update_when_notebook_is_private_to_another_account() {
        NoteTagUpdateRequest request = new NoteTagUpdateRequest();
        request.setNoteTagId(PRIVATE_TAG_ID);
        request.setName("public now");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_TAG_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_delete_note_tag_with_its_assignments() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(NOTE_TAG_BASE_URL + "/{noteTagId}", URGENT_TAG_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        List<NoteTagDto> noteTags = listTags(OWNER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID);

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(noteTags)
                .extracting(NoteTagDto::getNoteTagId)
                .containsExactly(LATER_TAG_ID);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).isEmpty();
        assertThat(jdbcTemplate.queryForObject(COUNT_ASSIGNMENTS_WITH_PASSIVE_ID_SQL, Long.class, URGENT_TAG_ID)).isEqualTo(1L);
        List<String> activityTypes = jdbcTemplate.queryForList(NOTE_TAG_ACTIVITY_TYPES_SQL, String.class, URGENT_TAG_ID);
        assertThat(activityTypes).containsExactly("NOTE_TAG_DELETED");
    }

    @Test
    void should_return_not_found_when_deleted_tag_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(NOTE_TAG_BASE_URL + "/{noteTagId}", "it-note-tag-unknown")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_assign_tag_of_the_same_notebook_to_note() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagId(LATER_TAG_ID);

        EntityExchangeResult<BaseResponse> assignResult = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assign")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(assignResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).containsExactly(LATER_TAG_ID, URGENT_TAG_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_TAG_ACTIVITY_SQL, LATER_TAG_ID, "NOTE_TAG_ASSIGNED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("note_id", ROOT_NOTE_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_not_duplicate_assignment_when_tag_is_assigned_twice() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagId(URGENT_TAG_ID);

        EntityExchangeResult<BaseResponse> assignResult = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assign")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(assignResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).containsExactly(URGENT_TAG_ID);
        assertThat(jdbcTemplate.queryForList(NOTE_TAG_ACTIVITY_TYPES_SQL, String.class, URGENT_TAG_ID)).isEmpty();
    }

    @Test
    void should_refuse_assigning_tag_of_another_notebook() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(CHILD_NOTE_ID);
        request.setNoteTagId(PRIVATE_TAG_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assign")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
        assertThat(activeTagIdsOf(CHILD_NOTE_ID)).isEmpty();
    }

    @Test
    void should_refuse_assigning_tag_when_account_is_not_in_workspace() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagId(LATER_TAG_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assign")
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_unassign_tag_from_note() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagId(URGENT_TAG_ID);

        EntityExchangeResult<BaseResponse> unassignResult = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/unassign")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(unassignResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).isEmpty();
        assertThat(jdbcTemplate.queryForObject(COUNT_ASSIGNMENTS_WITH_PASSIVE_ID_SQL, Long.class, URGENT_TAG_ID)).isEqualTo(1L);
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_TAG_ACTIVITY_SQL, URGENT_TAG_ID, "NOTE_TAG_UNASSIGNED");
        assertThat(activity)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("note_id", ROOT_NOTE_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_unassign_when_assignment_fields_are_blank() {
        AssignNoteTagRequest request = new AssignNoteTagRequest();
        request.setNoteId(ROOT_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/unassign")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_replace_note_tag_assignments_with_the_given_tags() {
        UpdateNoteTagAssignmentsRequest request = new UpdateNoteTagAssignmentsRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagIds(List.of(LATER_TAG_ID));

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assignments")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).containsExactly(LATER_TAG_ID);
        assertThat(jdbcTemplate.queryForObject(COUNT_ASSIGNMENTS_WITH_PASSIVE_ID_SQL, Long.class, URGENT_TAG_ID)).isEqualTo(1L);
        assertThat(jdbcTemplate.queryForList(NOTE_TAG_ACTIVITY_TYPES_SQL, String.class, URGENT_TAG_ID)).containsExactly("NOTE_TAG_UNASSIGNED");
        assertThat(jdbcTemplate.queryForList(NOTE_TAG_ACTIVITY_TYPES_SQL, String.class, LATER_TAG_ID)).containsExactly("NOTE_TAG_ASSIGNED");
    }

    @Test
    void should_keep_assignments_when_the_same_tags_are_given() {
        UpdateNoteTagAssignmentsRequest request = new UpdateNoteTagAssignmentsRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagIds(List.of(URGENT_TAG_ID));

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assignments")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).containsExactly(URGENT_TAG_ID);
        assertThat(jdbcTemplate.queryForObject(COUNT_ASSIGNMENTS_WITH_PASSIVE_ID_SQL, Long.class, URGENT_TAG_ID)).isZero();
        assertThat(jdbcTemplate.queryForList(NOTE_TAG_ACTIVITY_TYPES_SQL, String.class, URGENT_TAG_ID)).isEmpty();
    }

    @Test
    void should_refuse_assignment_update_when_a_tag_is_of_another_notebook() {
        UpdateNoteTagAssignmentsRequest request = new UpdateNoteTagAssignmentsRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setNoteTagIds(List.of(LATER_TAG_ID, PRIVATE_TAG_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assignments")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
        assertThat(activeTagIdsOf(ROOT_NOTE_ID)).containsExactly(URGENT_TAG_ID);
    }

    @Test
    void should_refuse_assignment_update_when_tag_list_is_missing() {
        UpdateNoteTagAssignmentsRequest request = new UpdateNoteTagAssignmentsRequest();
        request.setNoteId(ROOT_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_TAG_BASE_URL + "/assignments")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private List<NoteTagDto> listTags(String accountId, String notebookId) {
        EntityExchangeResult<NoteTagListingResponse> result = restTestClient.get()
                .uri(NOTE_TAG_BASE_URL + "/notebook/{notebookId}", notebookId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(NoteTagListingResponse.class)
                .returnResult();
        return result.getResponseBody().getNoteTagDtoList();
    }

    private List<String> activeTagIdsOf(String noteId) {
        return jdbcTemplate.queryForList(ACTIVE_TAG_IDS_OF_NOTE_SQL, String.class, noteId);
    }
}
