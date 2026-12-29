package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.request.note.NoteInitializeRequest;
import co.jinear.core.model.request.note.NoteMoveRequest;
import co.jinear.core.model.request.note.NoteUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql", "classpath:sql/note_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/note_revert.sql", "classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NoteOperationControllerIT extends BaseIT {

    private static final String NOTE_OPERATION_BASE_URL = "/v1/note/workspace/{workspaceId}/operation";
    private static final String NOTE_FILTER_URL = "/v1/note/filter";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PUBLIC_NOTEBOOK_ID = "it-notebook";
    private static final String PRIVATE_NOTEBOOK_ID = "it-notebook-private";
    private static final String OUTSIDER_NOTEBOOK_ID = "it-notebook-outsider";
    private static final String ROOT_NOTE_ID = "it-note-root";
    private static final String CHILD_NOTE_ID = "it-note-child";
    private static final String GRANDCHILD_NOTE_ID = "it-note-grandchild";
    private static final String SECOND_ROOT_NOTE_ID = "it-note-second-root";
    private static final String PRIVATE_NOTE_ID = "it-note-private";
    private static final String OWNER_DRAFT_NOTE_ID = "it-note-draft-owner";
    private static final String OUTSIDER_NOTE_ID = "it-note-outsider";
    private static final String EMPTY_DOC_STATE = "AAA=";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NOTE_PASSIVE_ID_SQL = "SELECT passive_id FROM note WHERE note_id = ?";
    private static final String NOTE_ACTIVITY_SQL = "SELECT workspace_id, project_id, notebook_id, performed_by, performed_by_session_id, related_object_id, old_state, new_state FROM workspace_activity WHERE note_id = ? AND activity_type = ?";
    private static final String NOTE_ACTIVITY_TYPES_SQL = "SELECT activity_type FROM workspace_activity WHERE note_id = ?";
    private static final String COUNT_ACTIVE_TAG_ASSIGNMENTS_OF_NOTE_SQL = "SELECT COUNT(*) FROM note_tag_assignment WHERE note_id = ? AND passive_id IS NULL";
    private static final ParameterizedTypeReference<PageDtoResponse<NoteDto>> NOTE_PAGE = new ParameterizedTypeReference<>() {
    };

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_refuse_note_initialization_when_account_is_not_in_workspace() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setTitle("Plan");
        request.setBodyState(EMPTY_DOC_STATE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_note_initialization_when_notebook_is_private_to_another_account() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setNotebookId(PRIVATE_NOTEBOOK_ID);
        request.setTitle("Plan");
        request.setBodyState(EMPTY_DOC_STATE);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_note_initialization_when_body_state_is_blank() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setTitle("Plan");
        request.setBodyState("");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_note_initialization_without_session() {
        NoteInitializeRequest request = new NoteInitializeRequest();
        request.setBodyState(EMPTY_DOC_STATE);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_note_title_of_another_owner_in_public_notebook() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setTitle("Roadmap 2027");

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        NoteDto noteDto = retrieveNote(MEMBER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID, ROOT_NOTE_ID);

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(noteDto.getTitle()).isEqualTo("Roadmap 2027");
        assertThat(noteDto.getOwnerId()).isEqualTo(OWNER_ACCOUNT_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_ACTIVITY_SQL, ROOT_NOTE_ID, "NOTE_TITLE_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("related_object_id", ROOT_NOTE_ID)
                .containsEntry("old_state", "Roadmap")
                .containsEntry("new_state", "Roadmap 2027");
    }

    @Test
    void should_refuse_note_update_when_note_is_in_private_notebook_of_another_account() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(PRIVATE_NOTE_ID);
        request.setTitle("Not secret anymore");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_note_update_when_note_is_draft_of_another_account() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(OWNER_DRAFT_NOTE_ID);
        request.setTitle("Taken over");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_note_update_when_note_is_in_another_workspace() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(OUTSIDER_NOTE_ID);
        request.setTitle("Cross workspace");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_note_update_when_account_is_not_in_workspace() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setTitle("Outsider title");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_note_update_when_title_is_missing() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId(ROOT_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_return_not_found_when_updated_note_does_not_exist() {
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteId("it-note-unknown");
        request.setTitle("Ghost");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_change_notebook_of_note_with_its_children_and_detach_it_from_its_parent() {
        EntityExchangeResult<BaseResponse> changeResult = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}/change-notebook/{notebookId}", WORKSPACE_ID, CHILD_NOTE_ID, PRIVATE_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        NoteDto childNoteDto = retrieveNote(OWNER_ACCOUNT_ID, PRIVATE_NOTEBOOK_ID, CHILD_NOTE_ID);
        NoteDto grandchildNoteDto = retrieveNote(OWNER_ACCOUNT_ID, PRIVATE_NOTEBOOK_ID, GRANDCHILD_NOTE_ID);
        List<NoteDto> childrenOfRootNote = filterNotes(OWNER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID, ROOT_NOTE_ID);

        assertThat(changeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(childNoteDto.getNotebookId()).isEqualTo(PRIVATE_NOTEBOOK_ID);
        assertThat(childNoteDto.getParentNoteId()).isNull();
        assertThat(grandchildNoteDto.getNotebookId()).isEqualTo(PRIVATE_NOTEBOOK_ID);
        assertThat(grandchildNoteDto.getParentNoteId()).isEqualTo(CHILD_NOTE_ID);
        assertThat(childrenOfRootNote).isEmpty();
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_ACTIVITY_SQL, CHILD_NOTE_ID, "NOTE_NOTEBOOK_CHANGED");
        assertThat(activity)
                .containsEntry("notebook_id", PRIVATE_NOTEBOOK_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", PUBLIC_NOTEBOOK_ID)
                .containsEntry("new_state", PRIVATE_NOTEBOOK_ID);
        assertThat(jdbcTemplate.queryForList(NOTE_ACTIVITY_TYPES_SQL, String.class, GRANDCHILD_NOTE_ID)).isEmpty();
    }

    @Test
    void should_move_own_draft_into_notebook() {
        EntityExchangeResult<BaseResponse> changeResult = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}/change-notebook/{notebookId}", WORKSPACE_ID, OWNER_DRAFT_NOTE_ID, PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        NoteDto noteDto = retrieveNote(MEMBER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID, OWNER_DRAFT_NOTE_ID);

        assertThat(changeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(noteDto.getNotebookId()).isEqualTo(PUBLIC_NOTEBOOK_ID);
    }

    @Test
    void should_refuse_moving_draft_of_another_account_into_notebook() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}/change-notebook/{notebookId}", WORKSPACE_ID, OWNER_DRAFT_NOTE_ID, PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject("SELECT notebook_id FROM note WHERE note_id = ?", String.class, OWNER_DRAFT_NOTE_ID)).isNull();
    }

    @Test
    void should_refuse_changing_notebook_to_notebook_of_another_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}/change-notebook/{notebookId}", WORKSPACE_ID, ROOT_NOTE_ID, OUTSIDER_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject("SELECT notebook_id FROM note WHERE note_id = ?", String.class, ROOT_NOTE_ID)).isEqualTo(PUBLIC_NOTEBOOK_ID);
    }

    @Test
    void should_move_note_to_the_root_of_its_notebook() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId(GRANDCHILD_NOTE_ID);

        EntityExchangeResult<BaseResponse> moveResult = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/move", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        NoteDto noteDto = retrieveNote(OWNER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID, GRANDCHILD_NOTE_ID);

        assertThat(moveResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(noteDto.getParentNoteId()).isNull();
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_ACTIVITY_SQL, GRANDCHILD_NOTE_ID, "NOTE_PARENT_NOTE_CHANGED");
        assertThat(activity)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", CHILD_NOTE_ID)
                .containsEntry("new_state", null);
    }

    @Test
    void should_refuse_moving_note_under_itself() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setParentNoteId(ROOT_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/move", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_moving_note_under_parent_in_another_notebook() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId(ROOT_NOTE_ID);
        request.setParentNoteId(PRIVATE_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/move", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_moving_note_when_note_id_is_blank() {
        NoteMoveRequest request = new NoteMoveRequest();
        request.setNoteId("");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTE_OPERATION_BASE_URL + "/move", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_delete_note_with_its_descendants_and_tag_assignments() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}", WORKSPACE_ID, ROOT_NOTE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        List<NoteDto> remainingRootNotes = filterNotes(OWNER_ACCOUNT_ID, PUBLIC_NOTEBOOK_ID, null);

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(remainingRootNotes)
                .extracting(NoteDto::getNoteId)
                .containsExactly(SECOND_ROOT_NOTE_ID);
        String rootPassiveId = jdbcTemplate.queryForObject(NOTE_PASSIVE_ID_SQL, String.class, ROOT_NOTE_ID);
        assertThat(rootPassiveId).isNotBlank();
        assertThat(jdbcTemplate.queryForObject(NOTE_PASSIVE_ID_SQL, String.class, CHILD_NOTE_ID)).isEqualTo(rootPassiveId);
        assertThat(jdbcTemplate.queryForObject(NOTE_PASSIVE_ID_SQL, String.class, GRANDCHILD_NOTE_ID)).isEqualTo(rootPassiveId);
        assertThat(jdbcTemplate.queryForObject(NOTE_PASSIVE_ID_SQL, String.class, SECOND_ROOT_NOTE_ID)).isNull();
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_TAG_ASSIGNMENTS_OF_NOTE_SQL, Long.class, ROOT_NOTE_ID)).isZero();
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTE_ACTIVITY_SQL, ROOT_NOTE_ID, "NOTE_DELETED");
        assertThat(activity)
                .containsEntry("notebook_id", PUBLIC_NOTEBOOK_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "Roadmap");
        assertThat(jdbcTemplate.queryForList(NOTE_ACTIVITY_TYPES_SQL, String.class, CHILD_NOTE_ID)).isEmpty();
    }

    @Test
    void should_refuse_note_deletion_when_note_is_in_private_notebook_of_another_account() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}", WORKSPACE_ID, PRIVATE_NOTE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject(NOTE_PASSIVE_ID_SQL, String.class, PRIVATE_NOTE_ID)).isNull();
    }

    @Test
    void should_refuse_note_deletion_without_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(NOTE_OPERATION_BASE_URL + "/{noteId}", WORKSPACE_ID, ROOT_NOTE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private NoteDto retrieveNote(String accountId, String notebookId, String noteId) {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(notebookId);
        request.setNoteId(noteId);
        EntityExchangeResult<PageDtoResponse<NoteDto>> result = restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(NOTE_PAGE)
                .returnResult();
        return result.getResponseBody().getPageData().getContent().getFirst();
    }

    private List<NoteDto> filterNotes(String accountId, String notebookId, String parentNoteId) {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(notebookId);
        request.setParentNoteId(parentNoteId);
        EntityExchangeResult<PageDtoResponse<NoteDto>> result = restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(NOTE_PAGE)
                .returnResult();
        return result.getResponseBody().getPageData().getContent();
    }
}
