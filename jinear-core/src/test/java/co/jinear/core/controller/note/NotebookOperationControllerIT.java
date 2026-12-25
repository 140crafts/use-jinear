package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.request.notebook.NotebookInitializeRequest;
import co.jinear.core.model.request.notebook.NotebookUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notebook.NotebookInitializeResponse;
import co.jinear.core.model.response.notebook.NotebookResponse;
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
class NotebookOperationControllerIT extends BaseIT {

    private static final String NOTEBOOK_OPERATION_BASE_URL = "/v1/notebook/operation";
    private static final String NOTEBOOK_BASE_URL = "/v1/notebook";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PUBLIC_NOTEBOOK_ID = "it-notebook";
    private static final String SHARED_NOTEBOOK_ID = "it-notebook-shared";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String COUNT_ACTIVE_NOTES_OF_NOTEBOOK_SQL = "SELECT COUNT(*) FROM note WHERE notebook_id = ? AND passive_id IS NULL";
    private static final String COUNT_ACTIVE_TAGS_OF_NOTEBOOK_SQL = "SELECT COUNT(*) FROM note_tag WHERE notebook_id = ? AND passive_id IS NULL";
    private static final String COUNT_ACTIVE_MEMBERS_OF_NOTEBOOK_SQL = "SELECT COUNT(*) FROM notebook_member WHERE notebook_id = ? AND passive_id IS NULL";
    private static final String COUNT_ACTIVE_TAG_ASSIGNMENTS_SQL = "SELECT COUNT(*) FROM note_tag_assignment WHERE note_tag_assignment_id = ? AND passive_id IS NULL";
    private static final String NOTEBOOK_PASSIVE_ID_SQL = "SELECT passive_id FROM notebook WHERE notebook_id = ?";
    private static final String NOTEBOOK_ACTIVITY_SQL = "SELECT workspace_id, project_id, note_id, performed_by, performed_by_session_id, related_object_id, old_state, new_state FROM workspace_activity WHERE notebook_id = ? AND activity_type = ?";
    private static final String NOTEBOOK_ACTIVITY_TYPES_SQL = "SELECT activity_type FROM workspace_activity WHERE notebook_id = ?";
    private static final String COUNT_NOTES_WITH_PASSIVE_ID_SQL = "SELECT COUNT(*) FROM note WHERE passive_id = ?";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_initialize_notebook_owned_by_current_account() {
        NotebookInitializeRequest request = new NotebookInitializeRequest();
        request.setTitle("Design reviews");
        request.setDescription("Weekly design review notes");
        request.setVisibility(NotebookVisibilityType.SHARED);

        EntityExchangeResult<NotebookInitializeResponse> initializeResult = restTestClient.post()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(NotebookInitializeResponse.class)
                .returnResult();
        String notebookId = initializeResult.getResponseBody().getNotebookId();
        EntityExchangeResult<NotebookResponse> retrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", notebookId)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NotebookResponse.class)
                .returnResult();

        assertThat(initializeResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(notebookId).isNotBlank();
        NotebookDto notebookDto = retrieveResult.getResponseBody().getNotebookDto();
        assertThat(notebookDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(notebookDto.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(notebookDto.getTitle()).isEqualTo("Design reviews");
        assertThat(notebookDto.getDescription()).isEqualTo("Weekly design review notes");
        assertThat(notebookDto.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTEBOOK_ACTIVITY_SQL, notebookId, "NOTEBOOK_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("note_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("related_object_id", notebookId)
                .containsEntry("new_state", "Design reviews");
    }

    @Test
    void should_refuse_notebook_initialization_when_title_is_blank() {
        NotebookInitializeRequest request = new NotebookInitializeRequest();
        request.setTitle(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_notebook_initialization_when_account_is_not_in_workspace() {
        NotebookInitializeRequest request = new NotebookInitializeRequest();
        request.setTitle("Design reviews");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_notebook_initialization_without_session() {
        NotebookInitializeRequest request = new NotebookInitializeRequest();
        request.setTitle("Design reviews");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_update_notebook_title_description_and_visibility() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setTitle("Renamed");
        request.setDescription("Moved to private");
        request.setVisibility(NotebookVisibilityType.PRIVATE);

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.put()
                .uri(NOTEBOOK_OPERATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<NotebookResponse> ownerRetrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NotebookResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> memberRetrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        NotebookDto notebookDto = ownerRetrieveResult.getResponseBody().getNotebookDto();
        assertThat(notebookDto.getTitle()).isEqualTo("Renamed");
        assertThat(notebookDto.getDescription()).isEqualTo("Moved to private");
        assertThat(notebookDto.getVisibility()).isEqualTo(NotebookVisibilityType.PRIVATE);
        assertThat(memberRetrieveResult.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        List<String> activityTypes = jdbcTemplate.queryForList(NOTEBOOK_ACTIVITY_TYPES_SQL, String.class, PUBLIC_NOTEBOOK_ID);
        assertThat(activityTypes).containsExactlyInAnyOrder("NOTEBOOK_TITLE_CHANGED", "NOTEBOOK_DESCRIPTION_CHANGED", "NOTEBOOK_VISIBILITY_CHANGED");
        Map<String, Object> visibilityActivity = jdbcTemplate.queryForMap(NOTEBOOK_ACTIVITY_SQL, PUBLIC_NOTEBOOK_ID, "NOTEBOOK_VISIBILITY_CHANGED");
        assertThat(visibilityActivity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "PUBLIC_WITHIN_WORKSPACE")
                .containsEntry("new_state", "PRIVATE");
    }

    @Test
    void should_keep_notebook_visibility_when_update_has_no_visibility() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(SHARED_NOTEBOOK_ID);
        request.setTitle("Shared and renamed");

        EntityExchangeResult<BaseResponse> updateResult = restTestClient.put()
                .uri(NOTEBOOK_OPERATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<NotebookResponse> retrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NotebookResponse.class)
                .returnResult();

        assertThat(updateResult.getStatus()).isEqualTo(HttpStatus.OK);
        NotebookDto notebookDto = retrieveResult.getResponseBody().getNotebookDto();
        assertThat(notebookDto.getTitle()).isEqualTo("Shared and renamed");
        assertThat(notebookDto.getDescription()).isNull();
        assertThat(notebookDto.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
    }

    @Test
    void should_refuse_notebook_update_when_account_is_neither_notebook_owner_nor_workspace_admin() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setTitle("Renamed by member");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTEBOOK_OPERATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_notebook_update_when_account_is_not_in_workspace() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setTitle("Renamed by outsider");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTEBOOK_OPERATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_notebook_update_when_title_is_blank() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setTitle("");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(NOTEBOOK_OPERATION_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_delete_notebook_with_its_notes_tags_and_tag_assignments() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> retrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(retrieveResult.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
        String passiveId = jdbcTemplate.queryForObject(NOTEBOOK_PASSIVE_ID_SQL, String.class, PUBLIC_NOTEBOOK_ID);
        assertThat(passiveId).isNotBlank();
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_NOTES_OF_NOTEBOOK_SQL, Long.class, PUBLIC_NOTEBOOK_ID)).isZero();
        assertThat(jdbcTemplate.queryForObject(COUNT_NOTES_WITH_PASSIVE_ID_SQL, Long.class, passiveId)).isEqualTo(4L);
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_TAGS_OF_NOTEBOOK_SQL, Long.class, PUBLIC_NOTEBOOK_ID)).isZero();
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_TAG_ASSIGNMENTS_SQL, Long.class, "it-note-tag-assignment-root-urgent")).isZero();
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_NOTES_OF_NOTEBOOK_SQL, Long.class, "it-notebook-private")).isEqualTo(1L);
        List<String> activityTypes = jdbcTemplate.queryForList(NOTEBOOK_ACTIVITY_TYPES_SQL, String.class, PUBLIC_NOTEBOOK_ID);
        assertThat(activityTypes).containsExactly("NOTEBOOK_DELETED");
    }

    @Test
    void should_remove_notebook_members_when_shared_notebook_is_deleted() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_MEMBERS_OF_NOTEBOOK_SQL, Long.class, SHARED_NOTEBOOK_ID)).isZero();
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_NOTES_OF_NOTEBOOK_SQL, Long.class, SHARED_NOTEBOOK_ID)).isZero();
    }

    @Test
    void should_refuse_notebook_deletion_when_account_is_neither_notebook_owner_nor_workspace_admin() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deleteResult.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(jdbcTemplate.queryForObject(NOTEBOOK_PASSIVE_ID_SQL, String.class, PUBLIC_NOTEBOOK_ID)).isNull();
        assertThat(jdbcTemplate.queryForObject(COUNT_ACTIVE_NOTES_OF_NOTEBOOK_SQL, Long.class, PUBLIC_NOTEBOOK_ID)).isEqualTo(4L);
    }

    @Test
    void should_refuse_notebook_deletion_without_session() {
        EntityExchangeResult<Void> result = restTestClient.delete()
                .uri(NOTEBOOK_OPERATION_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
