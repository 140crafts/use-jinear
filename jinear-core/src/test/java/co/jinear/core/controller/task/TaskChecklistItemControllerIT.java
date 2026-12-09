package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.request.task.ChecklistItemLabelRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.ChecklistItemResponse;
import co.jinear.core.model.response.task.RetrieveChecklistResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_checklist_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_checklist_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskChecklistItemControllerIT extends BaseIT {

    private static final String CHECKLIST_BASE_URL = "/v1/task/checklist";
    private static final String CHECKLIST_ITEM_BASE_URL = "/v1/task/checklist/item";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String CHECKLIST_ID = "it-checklist";
    private static final String DOCS_ITEM_ID = "it-checklist-item-docs";
    private static final String TESTS_ITEM_ID = "it-checklist-item-tests";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_add_unchecked_item_to_checklist() {
        ChecklistItemLabelRequest request = new ChecklistItemLabelRequest();
        request.setChecklistId(CHECKLIST_ID);
        request.setLabel("Publish release notes");

        EntityExchangeResult<ChecklistItemResponse> result = restTestClient.post()
                .uri(CHECKLIST_ITEM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(ChecklistItemResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        ChecklistItemDto checklistItemDto = result.getResponseBody().getChecklistItemDto();
        assertThat(checklistItemDto.getChecklistItemId()).isNotBlank();
        assertThat(checklistItemDto.getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(checklistItemDto.getIsChecked()).isFalse();
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getLabel, ChecklistItemDto::getIsChecked)
                .containsExactlyInAnyOrder(
                        tuple("Write docs", false),
                        tuple("Write tests", true),
                        tuple("Publish release notes", false));
    }

    @Test
    void should_refuse_adding_item_when_account_is_not_in_workspace() {
        ChecklistItemLabelRequest request = new ChecklistItemLabelRequest();
        request.setChecklistId(CHECKLIST_ID);
        request.setLabel("Hidden item");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CHECKLIST_ITEM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems()).hasSize(2);
    }

    @Test
    void should_return_not_found_when_adding_item_to_unknown_checklist() {
        ChecklistItemLabelRequest request = new ChecklistItemLabelRequest();
        request.setChecklistId("it-checklist-unknown");
        request.setLabel("Lost item");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CHECKLIST_ITEM_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_check_item() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}/{checked}", DOCS_ITEM_ID, true)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getChecklistItemId, ChecklistItemDto::getIsChecked)
                .containsExactlyInAnyOrder(tuple(DOCS_ITEM_ID, true), tuple(TESTS_ITEM_ID, true));
    }

    @Test
    void should_uncheck_item() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}/{checked}", TESTS_ITEM_ID, false)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getChecklistItemId, ChecklistItemDto::getIsChecked)
                .containsExactlyInAnyOrder(tuple(DOCS_ITEM_ID, false), tuple(TESTS_ITEM_ID, false));
    }

    @Test
    void should_refuse_checking_item_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}/{checked}", DOCS_ITEM_ID, true)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getChecklistItemId, ChecklistItemDto::getIsChecked)
                .contains(tuple(DOCS_ITEM_ID, false));
    }

    @Test
    void should_return_not_found_when_checking_unknown_item() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}/{checked}", "it-checklist-item-unknown", true)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_edit_item_label() {
        ChecklistItemLabelRequest request = new ChecklistItemLabelRequest();
        request.setLabel("Write user docs");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}/label", DOCS_ITEM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getChecklistItemId, ChecklistItemDto::getLabel)
                .containsExactlyInAnyOrder(tuple(DOCS_ITEM_ID, "Write user docs"), tuple(TESTS_ITEM_ID, "Write tests"));
    }

    @Test
    void should_refuse_item_label_edit_when_account_is_not_in_workspace() {
        ChecklistItemLabelRequest request = new ChecklistItemLabelRequest();
        request.setLabel("Hijacked");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}/label", DOCS_ITEM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getLabel)
                .containsExactlyInAnyOrder("Write docs", "Write tests");
    }

    @Test
    void should_delete_item() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}", DOCS_ITEM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems())
                .extracting(ChecklistItemDto::getChecklistItemId)
                .containsExactly(TESTS_ITEM_ID);
    }

    @Test
    void should_return_not_found_when_deleting_item_twice() {
        restTestClient.delete()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}", DOCS_ITEM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectStatus()
                .isOk();

        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}", DOCS_ITEM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_item_deletion_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CHECKLIST_ITEM_BASE_URL + "/{checklistItemId}", DOCS_ITEM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        ChecklistDto persistedChecklistDto = retrieveChecklist();
        assertThat(persistedChecklistDto.getChecklistItems()).hasSize(2);
    }

    private ChecklistDto retrieveChecklist() {
        EntityExchangeResult<RetrieveChecklistResponse> result = restTestClient.get()
                .uri(CHECKLIST_BASE_URL + "/{checklistId}", CHECKLIST_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(RetrieveChecklistResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody().getChecklistDto();
    }
}
