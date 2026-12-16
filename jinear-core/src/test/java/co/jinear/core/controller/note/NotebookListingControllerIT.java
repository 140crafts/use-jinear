package co.jinear.core.controller.note;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notebook.NotebookResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/notebook_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/notebook_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class NotebookListingControllerIT extends BaseIT {

    private static final String NOTEBOOK_BASE_URL = "/v1/notebook";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PUBLIC_NOTEBOOK_ID = "it-notebook";
    private static final String PRIVATE_NOTEBOOK_ID = "it-notebook-private";
    private static final String SHARED_NOTEBOOK_ID = "it-notebook-shared";
    private static final String SHARED_EMPTY_NOTEBOOK_ID = "it-notebook-shared-empty";
    private static final String MEMBER_NOTEBOOK_ID = "it-notebook-of-member";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final ParameterizedTypeReference<PageDtoResponse<NotebookDto>> NOTEBOOK_PAGE = new ParameterizedTypeReference<>() {
    };

    @Test
    void should_retrieve_public_notebook_for_workspace_member() {
        EntityExchangeResult<NotebookResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NotebookResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        NotebookDto notebookDto = result.getResponseBody().getNotebookDto();
        assertThat(notebookDto.getNotebookId()).isEqualTo(PUBLIC_NOTEBOOK_ID);
        assertThat(notebookDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(notebookDto.getOwnerId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(notebookDto.getTitle()).isEqualTo("jinear-it");
        assertThat(notebookDto.getVisibility()).isEqualTo(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
    }

    @Test
    void should_retrieve_shared_notebook_for_notebook_member() {
        EntityExchangeResult<NotebookResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", SHARED_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NotebookResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        NotebookDto notebookDto = result.getResponseBody().getNotebookDto();
        assertThat(notebookDto.getTitle()).isEqualTo("Owner shared");
        assertThat(notebookDto.getDescription()).isEqualTo("Shared with the member");
        assertThat(notebookDto.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
    }

    @Test
    void should_retrieve_private_notebook_of_another_member_for_workspace_owner() {
        EntityExchangeResult<NotebookResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", MEMBER_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NotebookResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getNotebookDto().getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_private_notebook_retrieval_when_account_is_not_its_owner() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PRIVATE_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_shared_notebook_retrieval_when_account_is_not_a_notebook_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", SHARED_EMPTY_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_notebook_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_notebook_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", "it-notebook-unknown")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_notebook_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/{notebookId}", PUBLIC_NOTEBOOK_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_list_every_workspace_notebook_for_workspace_owner() {
        EntityExchangeResult<PageDtoResponse<NotebookDto>> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/workspace/{workspaceId}?page=0", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NOTEBOOK_PAGE)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getPageData().getContent())
                .extracting(NotebookDto::getNotebookId)
                .containsExactlyInAnyOrder(PUBLIC_NOTEBOOK_ID, PRIVATE_NOTEBOOK_ID, SHARED_NOTEBOOK_ID, SHARED_EMPTY_NOTEBOOK_ID, MEMBER_NOTEBOOK_ID);
    }

    @Test
    void should_list_only_accessible_workspace_notebooks_newest_first_for_workspace_member() {
        EntityExchangeResult<PageDtoResponse<NotebookDto>> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(NOTEBOOK_PAGE)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        PageDtoResponse.PageData<NotebookDto> pageData = result.getResponseBody().getPageData();
        assertThat(pageData.getContent())
                .extracting(NotebookDto::getNotebookId)
                .containsExactly(PUBLIC_NOTEBOOK_ID, MEMBER_NOTEBOOK_ID, SHARED_NOTEBOOK_ID);
        assertThat(pageData.getTotalElements()).isEqualTo(3L);
    }

    @Test
    void should_refuse_workspace_notebook_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(NOTEBOOK_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }
}
