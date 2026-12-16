package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.request.task.InitializeChecklistRequest;
import co.jinear.core.model.request.task.UpdateChecklistTitleRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.RetrieveChecklistResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_checklist_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_checklist_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskChecklistControllerIT extends BaseIT {

    private static final String CHECKLIST_BASE_URL = "/v1/task/checklist";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String TASK_ID = "it-checklist-task";
    private static final String CHECKLIST_ID = "it-checklist";
    private static final String DELETED_CHECKLIST_ID = "it-checklist-deleted";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_initialize_checklist_with_initial_item() {
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        request.setTitle("Review steps");
        request.setInitialItemLabel("Ask for review");

        EntityExchangeResult<RetrieveChecklistResponse> result = restTestClient.post()
                .uri(CHECKLIST_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RetrieveChecklistResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String checklistId = result.getResponseBody().getChecklistDto().getChecklistId();
        ChecklistDto persistedChecklistDto = retrieveChecklist(checklistId);
        assertThat(persistedChecklistDto.getTitle()).isEqualTo("Review steps");
        assertThat(persistedChecklistDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(persistedChecklistDto.getOwnerId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getLabel, ChecklistItemDto::getIsChecked)
                .containsExactly(tuple("Ask for review", false));
    }

    @Test
    void should_initialize_checklist_without_items_when_initial_item_label_is_missing() {
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        request.setTitle("Empty steps");

        EntityExchangeResult<RetrieveChecklistResponse> result = restTestClient.post()
                .uri(CHECKLIST_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(RetrieveChecklistResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        String checklistId = result.getResponseBody().getChecklistDto().getChecklistId();
        ChecklistDto persistedChecklistDto = retrieveChecklist(checklistId);
        assertThat(persistedChecklistDto.getTitle()).isEqualTo("Empty steps");
        assertThat(persistedChecklistDto.getChecklistItems()).isEmpty();
    }

    @Test
    void should_refuse_checklist_initialization_when_title_is_blank() {
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        request.setTitle(" ");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CHECKLIST_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_checklist_initialization_when_account_is_not_in_workspace() {
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        request.setTitle("Hidden steps");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CHECKLIST_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_checklist_initialization_without_session() {
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        request.setTitle("Hidden steps");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(CHECKLIST_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_checklist_with_active_items() {
        ChecklistDto checklistDto = retrieveChecklist(CHECKLIST_ID);

        assertThat(checklistDto.getTitle()).isEqualTo("Launch steps");
        assertThat(checklistDto.getTaskId()).isEqualTo(TASK_ID);
        assertThat(checklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getChecklistItemId, ChecklistItemDto::getLabel, ChecklistItemDto::getIsChecked)
                .containsExactlyInAnyOrder(
                        tuple("it-checklist-item-docs", "Write docs", false),
                        tuple("it-checklist-item-tests", "Write tests", true));
    }

    @Test
    void should_refuse_checklist_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_checklist_is_deleted() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", DELETED_CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_rename_checklist() {
        UpdateChecklistTitleRequest request = new UpdateChecklistTitleRequest();
        request.setTitle("Launch plan");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}/label", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        ChecklistDto persistedChecklistDto = retrieveChecklist(CHECKLIST_ID);
        assertThat(persistedChecklistDto.getTitle()).isEqualTo("Launch plan");
    }

    @Test
    void should_refuse_checklist_rename_when_title_is_blank() {
        UpdateChecklistTitleRequest request = new UpdateChecklistTitleRequest();
        request.setTitle("");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}/label", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_checklist_rename_when_account_is_not_in_workspace() {
        UpdateChecklistTitleRequest request = new UpdateChecklistTitleRequest();
        request.setTitle("Hijacked");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}/label", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        ChecklistDto persistedChecklistDto = retrieveChecklist(CHECKLIST_ID);
        assertThat(persistedChecklistDto.getTitle()).isEqualTo("Launch steps");
    }

    @Test
    void should_delete_checklist() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> retrieveResult = restTestClient.get()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_checklist_deletion_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        ChecklistDto persistedChecklistDto = retrieveChecklist(CHECKLIST_ID);
        assertThat(persistedChecklistDto.getChecklistId()).isEqualTo(CHECKLIST_ID);
    }

    private ChecklistDto retrieveChecklist(String checklistId) {
        EntityExchangeResult<RetrieveChecklistResponse> result = restTestClient.get()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", checklistId)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RetrieveChecklistResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody().getChecklistDto();
    }
}
