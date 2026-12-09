package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notetag.NoteTagAssignmentDto;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql", "classpath:sql/note_add.sql", "classpath:sql/note_task_link_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/note_task_link_revert.sql", "classpath:sql/note_revert.sql", "classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NoteFilterControllerIT extends BaseIT {

    private static final String NOTE_FILTER_URL = "/v1/note/filter";
    private static final String NOTES_LINKING_TASK_URL = "/v1/note/linking-task/{taskId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PUBLIC_NOTEBOOK_ID = "it-notebook";
    private static final String PRIVATE_NOTEBOOK_ID = "it-notebook-private";
    private static final String SHARED_NOTEBOOK_ID = "it-notebook-shared";
    private static final String ROOT_NOTE_ID = "it-note-root";
    private static final String CHILD_NOTE_ID = "it-note-child";
    private static final String SECOND_ROOT_NOTE_ID = "it-note-second-root";
    private static final String MEMBER_DRAFT_NOTE_ID = "it-note-draft-member";
    private static final String OWNER_DRAFT_NOTE_ID = "it-note-draft-owner";
    private static final String PRIVATE_NOTE_ID = "it-note-private";
    private static final String SHARED_NOTE_ID = "it-note-shared";
    private static final String OUTSIDER_NOTE_ID = "it-note-outsider";
    private static final String UNKNOWN_NOTE_ID = "it-note-unknown";
    private static final String LINKED_TASK_ID = "it-note-linked-task";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final ParameterizedTypeReference<PageDtoResponse<NoteDto>> NOTE_PAGE = new ParameterizedTypeReference<>() {
    };

    @Test
    void should_retrieve_root_notes_of_notebook_last_edited_first() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly(SECOND_ROOT_NOTE_ID, ROOT_NOTE_ID);
        assertThat(result.getResponseBody().getPageData().getTotalElements()).isEqualTo(2L);
    }

    @Test
    void should_retrieve_child_notes_by_parent_note() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setParentNoteId(ROOT_NOTE_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly(CHILD_NOTE_ID);
    }

    @Test
    void should_retrieve_note_by_id_with_its_notebook_body_tags_and_url() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);
        request.setNoteId(ROOT_NOTE_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<NoteDto> notes = result.getResponseBody().getPageData().getContent();
        assertThat(notes).hasSize(1);
        NoteDto noteDto = notes.getFirst();
        assertThat(noteDto.getNoteId()).isEqualTo(ROOT_NOTE_ID);
        assertThat(noteDto.getTitle()).isEqualTo("Roadmap");
        assertThat(noteDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(noteDto.getOwnerId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(noteDto.getRichTextId()).isEqualTo("it-rich-text-root");
        assertThat(noteDto.getRichText().getValue()).isEqualTo("<p>Roadmap body</p>");
        assertThat(noteDto.getNotebook().getTitle()).isEqualTo("jinear-it");
        assertThat(noteDto.getOwner().getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(noteDto.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/notebook/it-notebook/note/it-note-root");
        assertThat(noteDto.getNoteTagAssignments())
                .extracting(NoteTagAssignmentDto::getNoteTagId)
                .containsExactly("it-note-tag-urgent");
        assertThat(noteDto.getNoteTagAssignments())
                .extracting(assignment -> assignment.getNoteTag().getName())
                .containsExactly("urgent");
        assertThat(noteDto.getPath()).isNull();
    }

    @Test
    void should_retrieve_only_own_drafts_when_no_notebook_is_given() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> memberResult = filter(MEMBER_ACCOUNT_ID, request);
        EntityExchangeResult<PageDtoResponse<NoteDto>> ownerResult = filter(OWNER_ACCOUNT_ID, request);

        assertThat(memberResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(memberResult.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly(MEMBER_DRAFT_NOTE_ID);
        assertThat(ownerResult.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly(OWNER_DRAFT_NOTE_ID);
    }

    @Test
    void should_retrieve_notes_of_shared_notebook_for_notebook_member() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(SHARED_NOTEBOOK_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly("it-note-shared");
    }

    @Test
    void should_refuse_filter_when_notebook_is_private_to_another_account() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(PRIVATE_NOTEBOOK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_retrieve_note_of_shared_notebook_by_id_only_for_notebook_member() {
        NoteFilterRequest request = buildNoteIdRequest(SHARED_NOTE_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly(SHARED_NOTE_ID);
    }

    @Test
    void should_retrieve_own_draft_by_id_only() {
        NoteFilterRequest request = buildNoteIdRequest(OWNER_DRAFT_NOTE_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent())
                .extracting(NoteDto::getNoteId)
                .containsExactly(OWNER_DRAFT_NOTE_ID);
    }

    @Test
    void should_return_empty_page_when_note_id_is_unknown() {
        NoteFilterRequest request = buildNoteIdRequest(UNKNOWN_NOTE_ID);

        EntityExchangeResult<PageDtoResponse<NoteDto>> result = filter(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent()).isEmpty();
    }

    @Test
    void should_refuse_note_of_private_notebook_of_another_account_by_id_only() {
        NoteFilterRequest request = buildNoteIdRequest(PRIVATE_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = filterExpectingError(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_draft_of_another_account_by_id_only() {
        NoteFilterRequest request = buildNoteIdRequest(OWNER_DRAFT_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = filterExpectingError(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_note_of_another_workspace_by_id_only() {
        NoteFilterRequest request = buildNoteIdRequest(OUTSIDER_NOTE_ID);

        EntityExchangeResult<BaseResponse> result = filterExpectingError(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_filter_when_account_is_not_in_workspace() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_filter_when_workspace_is_missing() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setNotebookId(PUBLIC_NOTEBOOK_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_filter_without_session() {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_notes_linking_task_when_account_is_not_in_task_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTES_LINKING_TASK_URL, LINKED_TASK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_for_notes_linking_unknown_task() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTES_LINKING_TASK_URL, "it-task-unknown")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_notes_linking_task_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(NOTES_LINKING_TASK_URL, LINKED_TASK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private NoteFilterRequest buildNoteIdRequest(String noteId) {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNoteId(noteId);
        return request;
    }

    private EntityExchangeResult<BaseResponse> filterExpectingError(String accountId, NoteFilterRequest request) {
        return restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<PageDtoResponse<NoteDto>> filter(String accountId, NoteFilterRequest request) {
        return restTestClient.post()
                .uri(NOTE_FILTER_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(NOTE_PAGE)
                .returnResult();
    }
}
