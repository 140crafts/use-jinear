package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_custom_field_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_custom_field_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskCustomFieldValueControllerIT extends BaseIT {

    private static final String CUSTOM_FIELD_VALUE_URL = "/v1/task/update/{taskId}/custom-field/{taskCustomFieldId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String TASK_ID = "it-cf-task";
    private static final String WORKSPACE_TEXT_FIELD_ID = "it-cf-ws-text";
    private static final String WORKSPACE_NUMBER_FIELD_ID = "it-cf-ws-number";
    private static final String WORKSPACE_DATE_FIELD_ID = "it-cf-ws-date";
    private static final String DELETED_FIELD_ID = "it-cf-ws-deleted";
    private static final String PROJECT_SELECT_FIELD_ID = "it-cf-project-select";
    private static final String PROJECT_MEMBER_FIELD_ID = "it-cf-project-member";
    private static final String PROJECT_CHECKBOX_FIELD_ID = "it-cf-project-checkbox";
    private static final String PROJECT_TAGS_FIELD_ID = "it-cf-project-tags";
    private static final String OTHER_PROJECT_FIELD_ID = "it-cf-design-text";
    private static final String OTHER_WORKSPACE_FIELD_ID = "it-cf-outsider-text";
    private static final String HIGH_OPTION_ID = "it-cf-option-high";
    private static final String LOW_OPTION_ID = "it-cf-option-low";
    private static final String DELETED_OPTION_ID = "it-cf-option-old";
    private static final String BACKEND_OPTION_ID = "it-cf-option-backend";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NOT_AVAILABLE_IN_TASK_PROJECT_ERROR_CODE = "21005";
    private static final String REQUIRED_CANNOT_CLEAR_ERROR_CODE = "21203";
    private static final String VALUE_MISSING_ERROR_CODE = "21204";
    private static final String VALUE_NOT_FOR_TYPE_ERROR_CODE = "21205";
    private static final String TEXT_TOO_LONG_ERROR_CODE = "21206";
    private static final String TOO_MANY_DIGITS_ERROR_CODE = "21207";
    private static final String TOO_MANY_DECIMAL_PLACES_ERROR_CODE = "21208";
    private static final String SINGLE_VALUE_ONLY_ERROR_CODE = "21209";
    private static final String DUPLICATE_ID_ERROR_CODE = "21210";
    private static final String OPTION_NOT_ACTIVE_IN_FIELD_ERROR_CODE = "21211";
    private static final String NOT_PROJECT_MEMBER_ERROR_CODE = "21212";

    @Test
    void should_set_trimmed_text_value_and_return_it_on_task() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("  Acme Corp  ");

        EntityExchangeResult<TaskResponse> result = putValue(WORKSPACE_TEXT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto responseTaskDto = result.getResponseBody().getTaskDto();
        List<TaskCustomFieldValueDto> responseValues = valuesOf(responseTaskDto, WORKSPACE_TEXT_FIELD_ID);
        assertThat(responseValues)
                .extracting(TaskCustomFieldValueDto::getTextValue)
                .containsExactly("Acme Corp");
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, WORKSPACE_TEXT_FIELD_ID);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getTextValue)
                .containsExactly("Acme Corp");
    }

    @Test
    void should_return_fields_with_values_in_display_order_on_task() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("Acme Corp");

        EntityExchangeResult<TaskResponse> result = putValue(WORKSPACE_TEXT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto persistedTaskDto = retrieveTask();
        assertThat(persistedTaskDto.getCustomFieldsWithValues())
                .extracting(TaskCustomFieldWithValuesDto::getTaskCustomField)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId)
                .containsExactly(WORKSPACE_TEXT_FIELD_ID, WORKSPACE_DATE_FIELD_ID, PROJECT_SELECT_FIELD_ID);
    }

    @Test
    void should_set_number_value_with_allowed_decimal_places() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        BigDecimal estimate = new BigDecimal("12.5");
        request.setNumberValue(estimate);

        EntityExchangeResult<TaskResponse> result = putValue(WORKSPACE_NUMBER_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, WORKSPACE_NUMBER_FIELD_ID);
        assertThat(persistedValues).hasSize(1);
        assertThat(persistedValues.getFirst().getNumberValue()).isEqualByComparingTo(estimate);
    }

    @Test
    void should_refuse_number_value_with_more_decimal_places_than_allowed() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        BigDecimal estimate = new BigDecimal("12.55");
        request.setNumberValue(estimate);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(WORKSPACE_NUMBER_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TOO_MANY_DECIMAL_PLACES_ERROR_CODE);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, WORKSPACE_NUMBER_FIELD_ID);
        assertThat(persistedValues).isEmpty();
    }

    @Test
    void should_refuse_number_value_with_more_than_fifteen_digits() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        BigDecimal estimate = new BigDecimal("1234567890123456");
        request.setNumberValue(estimate);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(WORKSPACE_NUMBER_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TOO_MANY_DIGITS_ERROR_CODE);
    }

    @Test
    void should_replace_select_value_of_task() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> optionIds = List.of(HIGH_OPTION_ID);
        request.setOptionIds(optionIds);

        EntityExchangeResult<TaskResponse> result = putValue(PROJECT_SELECT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, PROJECT_SELECT_FIELD_ID);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getOptionId)
                .containsExactly(HIGH_OPTION_ID);
        assertThat(persistedValues.getFirst().getOption().getLabel()).isEqualTo("High");
    }

    @Test
    void should_refuse_two_options_for_single_value_select_field() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> optionIds = List.of(HIGH_OPTION_ID, LOW_OPTION_ID);
        request.setOptionIds(optionIds);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(PROJECT_SELECT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(SINGLE_VALUE_ONLY_ERROR_CODE);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, PROJECT_SELECT_FIELD_ID);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getOptionId)
                .containsExactly(LOW_OPTION_ID);
    }

    @Test
    void should_refuse_deleted_option_as_select_value() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> optionIds = List.of(DELETED_OPTION_ID);
        request.setOptionIds(optionIds);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(PROJECT_SELECT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(OPTION_NOT_ACTIVE_IN_FIELD_ERROR_CODE);
    }

    @Test
    void should_refuse_option_of_another_field_as_select_value() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> optionIds = List.of(BACKEND_OPTION_ID);
        request.setOptionIds(optionIds);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(PROJECT_SELECT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(OPTION_NOT_ACTIVE_IN_FIELD_ERROR_CODE);
    }

    @Test
    void should_refuse_same_option_twice_for_multiple_value_select_field() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> optionIds = List.of(BACKEND_OPTION_ID, BACKEND_OPTION_ID);
        request.setOptionIds(optionIds);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(PROJECT_TAGS_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(DUPLICATE_ID_ERROR_CODE);
    }

    @Test
    void should_set_project_members_as_member_values_ordered_by_username() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> accountIds = List.of(OWNER_ACCOUNT_ID, MEMBER_ACCOUNT_ID);
        request.setAccountIds(accountIds);

        EntityExchangeResult<TaskResponse> result = putValue(PROJECT_MEMBER_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, PROJECT_MEMBER_FIELD_ID);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getAccountId)
                .containsExactly(MEMBER_ACCOUNT_ID, OWNER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_member_value_when_account_is_not_in_task_project() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        List<String> accountIds = List.of(OUTSIDER_ACCOUNT_ID);
        request.setAccountIds(accountIds);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(PROJECT_MEMBER_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_PROJECT_MEMBER_ERROR_CODE);
    }

    @Test
    void should_set_checkbox_value() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setBooleanValue(false);

        EntityExchangeResult<TaskResponse> result = putValue(PROJECT_CHECKBOX_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, PROJECT_CHECKBOX_FIELD_ID);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getBooleanValue)
                .containsExactly(false);
    }

    @Test
    void should_replace_date_value() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        LocalDate launchDate = LocalDate.of(2026, 4, 15);
        request.setDateValue(launchDate);

        EntityExchangeResult<TaskResponse> result = putValue(WORKSPACE_DATE_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, WORKSPACE_DATE_FIELD_ID);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getDateValue)
                .containsExactly(launchDate);
    }

    @Test
    void should_refuse_text_value_for_number_field() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("twelve");

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(WORKSPACE_NUMBER_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(VALUE_NOT_FOR_TYPE_ERROR_CODE);
    }

    @Test
    void should_refuse_request_without_any_value() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("   ");

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(WORKSPACE_TEXT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(VALUE_MISSING_ERROR_CODE);
    }

    @Test
    void should_refuse_text_value_longer_than_limit() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        String longText = "a".repeat(1025);
        request.setTextValue(longText);

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(WORKSPACE_TEXT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(TEXT_TOO_LONG_ERROR_CODE);
    }

    @Test
    void should_accept_text_value_at_limit() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        String longestText = "a".repeat(1024);
        request.setTextValue(longestText);

        EntityExchangeResult<TaskResponse> result = putValue(WORKSPACE_TEXT_FIELD_ID, request, MEMBER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto responseTaskDto = result.getResponseBody().getTaskDto();
        List<TaskCustomFieldValueDto> responseValues = valuesOf(responseTaskDto, WORKSPACE_TEXT_FIELD_ID);
        assertThat(responseValues)
                .extracting(TaskCustomFieldValueDto::getTextValue)
                .containsExactly(longestText);
    }

    @Test
    void should_refuse_value_for_field_of_another_project() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("https://figma.test/file");

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(OTHER_PROJECT_FIELD_ID, request, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_AVAILABLE_IN_TASK_PROJECT_ERROR_CODE);
    }

    @Test
    void should_refuse_value_for_field_of_another_workspace() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("Leak");

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(OTHER_WORKSPACE_FIELD_ID, request, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_AVAILABLE_IN_TASK_PROJECT_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_field_is_deleted() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("Revived");

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(DELETED_FIELD_ID, request, OWNER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_value_when_account_is_not_in_workspace() {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setTextValue("Acme Corp");

        EntityExchangeResult<BaseResponse> result = putValueExpectingError(WORKSPACE_TEXT_FIELD_ID, request, OUTSIDER_ACCOUNT_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_clear_values_of_optional_field() {
        EntityExchangeResult<TaskResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_VALUE_URL, TASK_ID, PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TaskDto responseTaskDto = result.getResponseBody().getTaskDto();
        List<TaskCustomFieldValueDto> responseValues = valuesOf(responseTaskDto, PROJECT_SELECT_FIELD_ID);
        assertThat(responseValues).isEmpty();
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, PROJECT_SELECT_FIELD_ID);
        assertThat(persistedValues).isEmpty();
    }

    @Test
    void should_refuse_clearing_values_of_required_field() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_VALUE_URL, TASK_ID, WORKSPACE_DATE_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(REQUIRED_CANNOT_CLEAR_ERROR_CODE);
        TaskDto persistedTaskDto = retrieveTask();
        List<TaskCustomFieldValueDto> persistedValues = valuesOf(persistedTaskDto, WORKSPACE_DATE_FIELD_ID);
        LocalDate seededLaunchDate = LocalDate.of(2026, 3, 1);
        assertThat(persistedValues)
                .extracting(TaskCustomFieldValueDto::getDateValue)
                .containsExactly(seededLaunchDate);
    }

    @Test
    void should_refuse_clearing_values_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_VALUE_URL, TASK_ID, PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    private EntityExchangeResult<TaskResponse> putValue(String taskCustomFieldId, TaskCustomFieldValueRequest request, String accountId) {
        return restTestClient.put()
                .uri(CUSTOM_FIELD_VALUE_URL, TASK_ID, taskCustomFieldId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> putValueExpectingError(String taskCustomFieldId, TaskCustomFieldValueRequest request, String accountId) {
        return restTestClient.put()
                .uri(CUSTOM_FIELD_VALUE_URL, TASK_ID, taskCustomFieldId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private TaskDto retrieveTask() {
        EntityExchangeResult<TaskResponse> result = restTestClient.get()
                .uri("/v1/task/from-workspace/{workspaceName}/{projectTag}-{tagNo}", "jinear-it", "jit", 1)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody().getTaskDto();
    }

    private List<TaskCustomFieldValueDto> valuesOf(TaskDto taskDto, String taskCustomFieldId) {
        return taskDto.getCustomFieldsWithValues().stream()
                .filter(fieldWithValues -> taskCustomFieldId.equals(fieldWithValues.getTaskCustomField().getTaskCustomFieldId()))
                .map(TaskCustomFieldWithValuesDto::getValues)
                .flatMap(List::stream)
                .toList();
    }
}
