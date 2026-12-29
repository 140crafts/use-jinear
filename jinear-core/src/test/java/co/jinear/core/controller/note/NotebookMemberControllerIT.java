package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.notebook.NotebookMemberDto;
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

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NotebookMemberControllerIT extends BaseIT {

    private static final String NOTEBOOK_MEMBER_BASE_URL = "/v1/notebook/member";
    private static final String NOTEBOOK_BASE_URL = "/v1/notebook";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String PUBLIC_NOTEBOOK_ID = "it-notebook";
    private static final String PRIVATE_NOTEBOOK_ID = "it-notebook-private";
    private static final String SHARED_NOTEBOOK_ID = "it-notebook-shared";
    private static final String SHARED_EMPTY_NOTEBOOK_ID = "it-notebook-shared-empty";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NOTEBOOK_MEMBER_ACTIVITY_SQL = "SELECT workspace_id, project_id, performed_by, performed_by_session_id, related_object_id FROM workspace_activity WHERE notebook_id = ? AND activity_type = ?";
    private static final String NOTEBOOK_ACTIVITY_TYPES_SQL = "SELECT activity_type FROM workspace_activity WHERE notebook_id = ?";
    private static final ParameterizedTypeReference<PageDtoResponse<NotebookMemberDto>> NOTEBOOK_MEMBER_PAGE = new ParameterizedTypeReference<>() {
    };

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_members_of_shared_notebook() {
        EntityExchangeResult<PageDtoResponse<NotebookMemberDto>> result = restTestClient.get()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}?page=0", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NOTEBOOK_MEMBER_PAGE)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent()).hasSize(1);
        NotebookMemberDto notebookMemberDto = result.getResponseBody().getPageData().getContent().getFirst();
        assertThat(notebookMemberDto.getNotebookMemberId()).isEqualTo("it-notebook-member-member");
        assertThat(notebookMemberDto.getNotebookId()).isEqualTo(SHARED_NOTEBOOK_ID);
        assertThat(notebookMemberDto.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(notebookMemberDto.getWorkspaceId()).isEqualTo("it-workspace");
    }

    @Test
    void should_refuse_member_listing_when_account_has_no_notebook_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}", PRIVATE_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_member_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_add_workspace_member_to_shared_notebook_and_give_access() {
        EntityExchangeResult<BaseResponse> addResult = restTestClient.post()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_EMPTY_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> memberRetrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", SHARED_EMPTY_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<PageDtoResponse<NotebookMemberDto>> listResult = restTestClient.get()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}", SHARED_EMPTY_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NOTEBOOK_MEMBER_PAGE)
                .returnResult();

        assertThat(addResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(memberRetrieveResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(listResult.getResponseBody().getPageData().getContent())
                .extracting(NotebookMemberDto::getAccountId)
                .containsExactly(MEMBER_ACCOUNT_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTEBOOK_MEMBER_ACTIVITY_SQL, SHARED_EMPTY_NOTEBOOK_ID, "NOTEBOOK_MEMBER_ADDED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("related_object_id", MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_not_duplicate_membership_when_account_is_added_twice() {
        EntityExchangeResult<BaseResponse> secondAddResult = restTestClient.post()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<PageDtoResponse<NotebookMemberDto>> listResult = restTestClient.get()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NOTEBOOK_MEMBER_PAGE)
                .returnResult();

        assertThat(secondAddResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(listResult.getResponseBody().getPageData().getTotalElements()).isEqualTo(1L);
        List<String> activityTypes = jdbcTemplate.queryForList(NOTEBOOK_ACTIVITY_TYPES_SQL, String.class, SHARED_NOTEBOOK_ID);
        assertThat(activityTypes).isEmpty();
    }

    @Test
    void should_refuse_adding_member_when_notebook_is_not_shared() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", PUBLIC_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_member_when_added_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_EMPTY_NOTEBOOK_ID, OUTSIDER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_member_when_account_cannot_manage_notebook() {
        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_EMPTY_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_adding_member_without_session() {
        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_EMPTY_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_remove_member_from_shared_notebook_and_take_access_back() {
        EntityExchangeResult<BaseResponse> removeResult = restTestClient.delete()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> memberRetrieveResult = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<PageDtoResponse<NotebookMemberDto>> listResult = restTestClient.get()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NOTEBOOK_MEMBER_PAGE)
                .returnResult();

        assertThat(removeResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(memberRetrieveResult.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(listResult.getResponseBody().getPageData().getContent()).isEmpty();
        Map<String, Object> activity = jdbcTemplate.queryForMap(NOTEBOOK_MEMBER_ACTIVITY_SQL, SHARED_NOTEBOOK_ID, "NOTEBOOK_MEMBER_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("related_object_id", MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_return_not_found_when_removed_account_is_not_a_notebook_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_EMPTY_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_removing_member_when_account_cannot_manage_notebook() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(NOTEBOOK_MEMBER_BASE_URL + "/{notebookId}/account/{accountId}", SHARED_NOTEBOOK_ID, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }
}
