package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldOptionResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_custom_field_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_custom_field_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskCustomFieldControllerIT extends BaseIT {

    private static final String CUSTOM_FIELD_BASE_URL = "/v1/task/custom-field";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String WORKSPACE_TEXT_FIELD_ID = "it-cf-ws-text";
    private static final String WORKSPACE_NUMBER_FIELD_ID = "it-cf-ws-number";
    private static final String WORKSPACE_DATE_FIELD_ID = "it-cf-ws-date";
    private static final String DELETED_FIELD_ID = "it-cf-ws-deleted";
    private static final String PROJECT_SELECT_FIELD_ID = "it-cf-project-select";
    private static final String PROJECT_MEMBER_FIELD_ID = "it-cf-project-member";
    private static final String PROJECT_CHECKBOX_FIELD_ID = "it-cf-project-checkbox";
    private static final String PROJECT_TAGS_FIELD_ID = "it-cf-project-tags";
    private static final String HIGH_OPTION_ID = "it-cf-option-high";
    private static final String LOW_OPTION_ID = "it-cf-option-low";
    private static final String BACKEND_OPTION_ID = "it-cf-option-backend";
    private static final String INVALID_COLOR_ERROR_CODE = "006";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NAME_TAKEN_ERROR_CODE = "21002";
    private static final String REORDER_LIST_MISMATCH_ERROR_CODE = "21003";
    private static final String SETTING_NOT_FOR_TYPE_ERROR_CODE = "21004";
    private static final String OPTION_LABEL_TAKEN_ERROR_CODE = "21102";
    private static final String OPTION_REORDER_LIST_MISMATCH_ERROR_CODE = "21103";
    private static final String ACTIVITY_SQL = "select workspace_id, project_id, task_id, performed_by, performed_by_session_id, old_state, new_state from workspace_activity where related_object_id = ? and activity_type = ?";
    private static final String ACTIVITY_COUNT_SQL = "select count(*) from workspace_activity";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_list_workspace_fields_first_then_project_own_fields_in_order() {
        List<TaskCustomFieldDto> fields = retrieveWorkspaceAndProjectFields();

        assertThat(fields)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId, TaskCustomFieldDto::getName, TaskCustomFieldDto::getFieldType)
                .containsExactly(
                        tuple(WORKSPACE_TEXT_FIELD_ID, "Customer", TaskCustomFieldType.TEXT),
                        tuple(WORKSPACE_NUMBER_FIELD_ID, "Estimate", TaskCustomFieldType.NUMBER),
                        tuple(WORKSPACE_DATE_FIELD_ID, "Launch date", TaskCustomFieldType.DATE),
                        tuple(PROJECT_SELECT_FIELD_ID, "Priority", TaskCustomFieldType.SELECT),
                        tuple(PROJECT_MEMBER_FIELD_ID, "Reviewers", TaskCustomFieldType.MEMBER),
                        tuple(PROJECT_CHECKBOX_FIELD_ID, "Approved", TaskCustomFieldType.CHECKBOX),
                        tuple(PROJECT_TAGS_FIELD_ID, "Tags", TaskCustomFieldType.SELECT));
        TaskCustomFieldDto selectField = fields.get(3);
        assertThat(selectField.getActiveOptions())
                .extracting(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId, TaskCustomFieldOptionDto::getLabel, TaskCustomFieldOptionDto::getColor)
                .containsExactly(tuple(HIGH_OPTION_ID, "High", "E03131"), tuple(LOW_OPTION_ID, "Low", null));
    }

    @Test
    void should_refuse_combined_field_listing_when_account_is_not_project_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}/workspace-and-project-fields", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_list_workspace_fields_only() {
        List<TaskCustomFieldDto> fields = retrieveWorkspaceFieldsOnly();

        assertThat(fields)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId)
                .containsExactly(WORKSPACE_TEXT_FIELD_ID, WORKSPACE_NUMBER_FIELD_ID, WORKSPACE_DATE_FIELD_ID);
    }

    @Test
    void should_refuse_workspace_field_listing_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}/workspace-fields-only", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_define_workspace_field_at_end_of_workspace_fields() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("  Contract id  ");
        request.setDescription("  ");
        request.setFieldType(TaskCustomFieldType.TEXT);
        request.setShowOnCard(true);

        EntityExchangeResult<TaskCustomFieldResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskCustomFieldDto createdField = result.getResponseBody().getTaskCustomFieldDto();
        assertThat(createdField.getName()).isEqualTo("Contract id");
        assertThat(createdField.getDescription()).isNull();
        assertThat(createdField.getProjectId()).isNull();
        assertThat(createdField.getOrder()).isEqualTo(3);
        assertThat(createdField.getShowOnCard()).isTrue();
        assertThat(createdField.getRequired()).isFalse();
        List<TaskCustomFieldDto> workspaceFields = retrieveWorkspaceFieldsOnly();
        assertThat(workspaceFields)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId)
                .containsExactly(WORKSPACE_TEXT_FIELD_ID, WORKSPACE_NUMBER_FIELD_ID, WORKSPACE_DATE_FIELD_ID, createdField.getTaskCustomFieldId());
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, createdField.getTaskCustomFieldId(), "TASK_CUSTOM_FIELD_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", null)
                .containsEntry("task_id", null)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "Contract id");
    }

    @Test
    void should_define_project_select_field_with_initial_options() {
        TaskCustomFieldOptionRequest alphaOption = new TaskCustomFieldOptionRequest();
        alphaOption.setLabel("Alpha");
        TaskCustomFieldOptionRequest betaOption = new TaskCustomFieldOptionRequest();
        betaOption.setLabel("Beta");
        betaOption.setColor("1C7ED6");
        List<TaskCustomFieldOptionRequest> initialOptions = List.of(alphaOption, betaOption);
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Stage");
        request.setFieldType(TaskCustomFieldType.SELECT);
        request.setAllowMultipleValues(true);
        request.setMembersCanAddOptions(true);
        request.setInitialOptions(initialOptions);

        EntityExchangeResult<TaskCustomFieldResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskCustomFieldDto createdField = result.getResponseBody().getTaskCustomFieldDto();
        assertThat(createdField.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(createdField.getOrder()).isEqualTo(4);
        assertThat(createdField.getAllowMultipleValues()).isTrue();
        assertThat(createdField.getMembersCanAddOptions()).isTrue();
        assertThat(createdField.getActiveOptions())
                .extracting(TaskCustomFieldOptionDto::getLabel, TaskCustomFieldOptionDto::getColor, TaskCustomFieldOptionDto::getOrder)
                .containsExactly(tuple("Alpha", null, 0), tuple("Beta", "1C7ED6", 1));
        List<TaskCustomFieldDto> fields = retrieveWorkspaceAndProjectFields();
        assertThat(fields)
                .extracting(TaskCustomFieldDto::getName)
                .endsWith("Tags", "Stage");
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, createdField.getTaskCustomFieldId(), "TASK_CUSTOM_FIELD_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("new_state", "Stage");
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(1);
    }

    @Test
    void should_define_number_field_with_max_decimal_places() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Budget");
        request.setFieldType(TaskCustomFieldType.NUMBER);
        request.setMaxDecimalPlaces(2);
        request.setRequired(true);

        EntityExchangeResult<TaskCustomFieldResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskCustomFieldDto createdField = result.getResponseBody().getTaskCustomFieldDto();
        assertThat(createdField.getFieldType()).isEqualTo(TaskCustomFieldType.NUMBER);
        assertThat(createdField.getMaxDecimalPlaces()).isEqualTo(2);
        assertThat(createdField.getRequired()).isTrue();
        assertThat(createdField.getActiveOptions()).isEmpty();
    }

    @Test
    void should_refuse_workspace_field_definition_when_account_is_not_workspace_admin() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Contract id");
        request.setFieldType(TaskCustomFieldType.TEXT);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        List<TaskCustomFieldDto> workspaceFields = retrieveWorkspaceFieldsOnly();
        assertThat(workspaceFields).hasSize(3);
    }

    @Test
    void should_refuse_project_field_definition_when_account_is_not_project_admin() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Stage");
        request.setFieldType(TaskCustomFieldType.TEXT);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_project_field_with_name_of_workspace_field_ignoring_case() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("CUSTOMER");
        request.setFieldType(TaskCustomFieldType.TEXT);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NAME_TAKEN_ERROR_CODE);
    }

    @Test
    void should_allow_new_field_with_name_of_deleted_field() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Old field");
        request.setFieldType(TaskCustomFieldType.TEXT);

        EntityExchangeResult<TaskCustomFieldResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getTaskCustomFieldDto().getName()).isEqualTo("Old field");
    }

    @Test
    void should_refuse_multiple_values_setting_for_text_field() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Notes");
        request.setFieldType(TaskCustomFieldType.TEXT);
        request.setAllowMultipleValues(true);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(SETTING_NOT_FOR_TYPE_ERROR_CODE);
    }

    @Test
    void should_refuse_initial_options_with_same_label_ignoring_case() {
        TaskCustomFieldOptionRequest firstOption = new TaskCustomFieldOptionRequest();
        firstOption.setLabel("Alpha");
        TaskCustomFieldOptionRequest secondOption = new TaskCustomFieldOptionRequest();
        secondOption.setLabel(" alpha ");
        List<TaskCustomFieldOptionRequest> initialOptions = List.of(firstOption, secondOption);
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Stage");
        request.setFieldType(TaskCustomFieldType.SELECT);
        request.setInitialOptions(initialOptions);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(OPTION_LABEL_TAKEN_ERROR_CODE);
    }

    @Test
    void should_refuse_field_definition_when_max_decimal_places_is_above_six() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Budget");
        request.setFieldType(TaskCustomFieldType.NUMBER);
        request.setMaxDecimalPlaces(7);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_field_definition_without_field_type() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Budget");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_update_field_name_and_settings() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName(" Client ");
        request.setDescription("Paying client");
        request.setRequired(true);
        request.setShowOnCard(false);

        EntityExchangeResult<TaskCustomFieldResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldDto> workspaceFields = retrieveWorkspaceFieldsOnly();
        TaskCustomFieldDto updatedField = workspaceFields.getFirst();
        assertThat(updatedField.getTaskCustomFieldId()).isEqualTo(WORKSPACE_TEXT_FIELD_ID);
        assertThat(updatedField.getName()).isEqualTo("Client");
        assertThat(updatedField.getDescription()).isEqualTo("Paying client");
        assertThat(updatedField.getRequired()).isTrue();
        assertThat(updatedField.getShowOnCard()).isFalse();
        assertThat(updatedField.getFieldType()).isEqualTo(TaskCustomFieldType.TEXT);
        Map<String, Object> nameActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, WORKSPACE_TEXT_FIELD_ID, "TASK_CUSTOM_FIELD_NAME_CHANGED");
        assertThat(nameActivity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", null)
                .containsEntry("old_state", "Customer")
                .containsEntry("new_state", "Client");
        Map<String, Object> descriptionActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, WORKSPACE_TEXT_FIELD_ID, "TASK_CUSTOM_FIELD_DESCRIPTION_CHANGED");
        assertThat(descriptionActivity)
                .containsEntry("old_state", "Name of the customer")
                .containsEntry("new_state", "Paying client");
        Map<String, Object> requiredActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, WORKSPACE_TEXT_FIELD_ID, "TASK_CUSTOM_FIELD_REQUIRED_CHANGED");
        assertThat(requiredActivity)
                .containsEntry("old_state", "false")
                .containsEntry("new_state", "true");
        Map<String, Object> showOnCardActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, WORKSPACE_TEXT_FIELD_ID, "TASK_CUSTOM_FIELD_SHOW_ON_CARD_CHANGED");
        assertThat(showOnCardActivity)
                .containsEntry("old_state", "true")
                .containsEntry("new_state", "false");
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(4);
    }

    @Test
    void should_define_field_with_icon_and_icon_color() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Launch");
        request.setFieldType(TaskCustomFieldType.DATE);
        request.setIcon(AppIconEnumType.ROCKET);
        request.setIconColor("2863d9");

        EntityExchangeResult<TaskCustomFieldResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskCustomFieldDto createdField = result.getResponseBody().getTaskCustomFieldDto();
        assertThat(createdField.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(createdField.getIconColor()).isEqualTo("2863d9");
        List<TaskCustomFieldDto> workspaceFields = retrieveWorkspaceFieldsOnly();
        TaskCustomFieldDto listedField = workspaceFields.getLast();
        assertThat(listedField.getTaskCustomFieldId()).isEqualTo(createdField.getTaskCustomFieldId());
        assertThat(listedField.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(listedField.getIconColor()).isEqualTo("2863d9");
    }

    @Test
    void should_refuse_field_definition_with_invalid_icon_color() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        request.setName("Launch");
        request.setFieldType(TaskCustomFieldType.DATE);
        request.setIconColor("orange");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_COLOR_ERROR_CODE);
    }

    @Test
    void should_set_icon_and_icon_color_with_field_update_and_clear_them_when_next_update_has_none() {
        TaskCustomFieldUpdateRequest requestWithIconAndIconColor = new TaskCustomFieldUpdateRequest();
        requestWithIconAndIconColor.setName("Client");
        requestWithIconAndIconColor.setIcon(AppIconEnumType.BRIEFCASE);
        requestWithIconAndIconColor.setIconColor("3a9a4f");
        TaskCustomFieldUpdateRequest requestWithoutIconAndIconColor = new TaskCustomFieldUpdateRequest();
        requestWithoutIconAndIconColor.setName("Client");

        EntityExchangeResult<TaskCustomFieldResponse> resultWithIconAndIconColor = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(requestWithIconAndIconColor)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();
        TaskCustomFieldDto fieldWithIconAndIconColor = retrieveWorkspaceFieldsOnly().getFirst();
        EntityExchangeResult<TaskCustomFieldResponse> resultWithoutIconAndIconColor = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(requestWithoutIconAndIconColor)
                .exchange()
                .expectBody(TaskCustomFieldResponse.class)
                .returnResult();
        TaskCustomFieldDto fieldWithoutIconAndIconColor = retrieveWorkspaceFieldsOnly().getFirst();

        assertThat(resultWithIconAndIconColor.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(fieldWithIconAndIconColor.getTaskCustomFieldId()).isEqualTo(WORKSPACE_TEXT_FIELD_ID);
        assertThat(fieldWithIconAndIconColor.getIcon()).isEqualTo(AppIconEnumType.BRIEFCASE);
        assertThat(fieldWithIconAndIconColor.getIconColor()).isEqualTo("3a9a4f");
        assertThat(resultWithoutIconAndIconColor.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(fieldWithoutIconAndIconColor.getIcon()).isNull();
        assertThat(fieldWithoutIconAndIconColor.getIconColor()).isNull();
    }

    @Test
    void should_refuse_field_update_with_invalid_icon_color() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName("Client");
        request.setIconColor("orange");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_COLOR_ERROR_CODE);
    }

    @Test
    void should_refuse_max_decimal_places_update_for_text_field() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName("Customer");
        request.setMaxDecimalPlaces(2);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(SETTING_NOT_FOR_TYPE_ERROR_CODE);
    }

    @Test
    void should_refuse_field_update_with_name_of_another_field() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName("estimate");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NAME_TAKEN_ERROR_CODE);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isZero();
    }

    @Test
    void should_refuse_field_update_when_account_is_not_workspace_admin() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName("Client");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        List<TaskCustomFieldDto> workspaceFields = retrieveWorkspaceFieldsOnly();
        assertThat(workspaceFields.getFirst().getName()).isEqualTo("Customer");
    }

    @Test
    void should_return_not_found_when_updating_deleted_field() {
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        request.setName("Revived");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", DELETED_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_reorder_workspace_fields() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        List<String> orderedFieldIds = List.of(WORKSPACE_DATE_FIELD_ID, WORKSPACE_TEXT_FIELD_ID, WORKSPACE_NUMBER_FIELD_ID);
        request.setOrderedTaskCustomFieldIds(orderedFieldIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}/reorder-workspace-fields", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldDto> workspaceFields = retrieveWorkspaceFieldsOnly();
        assertThat(workspaceFields)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId, TaskCustomFieldDto::getOrder)
                .containsExactly(tuple(WORKSPACE_DATE_FIELD_ID, 0), tuple(WORKSPACE_TEXT_FIELD_ID, 1), tuple(WORKSPACE_NUMBER_FIELD_ID, 2));
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, WORKSPACE_ID, "TASK_CUSTOM_FIELD_ORDER_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", null);
    }

    @Test
    void should_refuse_workspace_field_reorder_when_a_field_is_missing() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        List<String> orderedFieldIds = List.of(WORKSPACE_DATE_FIELD_ID, WORKSPACE_TEXT_FIELD_ID);
        request.setOrderedTaskCustomFieldIds(orderedFieldIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}/reorder-workspace-fields", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(REORDER_LIST_MISMATCH_ERROR_CODE);
    }

    @Test
    void should_refuse_field_reorder_when_list_is_empty() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        List<String> orderedFieldIds = List.of();
        request.setOrderedTaskCustomFieldIds(orderedFieldIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}/reorder-workspace-fields", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_reorder_project_own_fields() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        List<String> orderedFieldIds = List.of(PROJECT_TAGS_FIELD_ID, PROJECT_SELECT_FIELD_ID, PROJECT_MEMBER_FIELD_ID, PROJECT_CHECKBOX_FIELD_ID);
        request.setOrderedTaskCustomFieldIds(orderedFieldIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}/reorder-project-own-fields", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldDto> fields = retrieveWorkspaceAndProjectFields();
        assertThat(fields)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId)
                .containsExactly(WORKSPACE_TEXT_FIELD_ID, WORKSPACE_NUMBER_FIELD_ID, WORKSPACE_DATE_FIELD_ID,
                        PROJECT_TAGS_FIELD_ID, PROJECT_SELECT_FIELD_ID, PROJECT_MEMBER_FIELD_ID, PROJECT_CHECKBOX_FIELD_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PROJECT_ID, "TASK_CUSTOM_FIELD_ORDER_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID);
    }

    @Test
    void should_refuse_project_field_reorder_when_account_is_not_project_admin() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        List<String> orderedFieldIds = List.of(PROJECT_TAGS_FIELD_ID, PROJECT_SELECT_FIELD_ID, PROJECT_MEMBER_FIELD_ID, PROJECT_CHECKBOX_FIELD_ID);
        request.setOrderedTaskCustomFieldIds(orderedFieldIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}/reorder-project-own-fields", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_delete_field_with_its_values_and_close_order_gap() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldDto> fields = retrieveWorkspaceAndProjectFields();
        assertThat(fields)
                .filteredOn(TaskCustomFieldDto::getProjectId, PROJECT_ID)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId, TaskCustomFieldDto::getOrder)
                .containsExactly(tuple(PROJECT_MEMBER_FIELD_ID, 0), tuple(PROJECT_CHECKBOX_FIELD_ID, 1), tuple(PROJECT_TAGS_FIELD_ID, 2));
        TaskDto taskDto = retrieveTask();
        assertThat(taskDto.getCustomFieldsWithValues())
                .extracting(TaskCustomFieldWithValuesDto::getTaskCustomField)
                .extracting(TaskCustomFieldDto::getTaskCustomFieldId)
                .containsExactly(WORKSPACE_DATE_FIELD_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PROJECT_SELECT_FIELD_ID, "TASK_CUSTOM_FIELD_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("old_state", "Priority")
                .containsEntry("new_state", null);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(1);
    }

    @Test
    void should_refuse_field_deletion_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        List<TaskCustomFieldDto> fields = retrieveWorkspaceAndProjectFields();
        assertThat(fields).hasSize(7);
    }

    @Test
    void should_add_option_at_end_of_options() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel(" Medium ");
        request.setColor("F59F00");

        EntityExchangeResult<TaskCustomFieldOptionResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldOptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TaskCustomFieldOptionDto createdOption = result.getResponseBody().getTaskCustomFieldOptionDto();
        assertThat(createdOption.getLabel()).isEqualTo("Medium");
        assertThat(createdOption.getOrder()).isEqualTo(2);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_SELECT_FIELD_ID);
        assertThat(activeOptions)
                .extracting(TaskCustomFieldOptionDto::getLabel, TaskCustomFieldOptionDto::getColor)
                .containsExactly(tuple("High", "E03131"), tuple("Low", null), tuple("Medium", "F59F00"));
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, createdOption.getTaskCustomFieldOptionId(), "TASK_CUSTOM_FIELD_OPTION_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("old_state", null)
                .containsEntry("new_state", "Medium");
    }

    @Test
    void should_refuse_option_from_member_when_members_cannot_add_options() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Medium");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_add_option_from_member_when_members_can_add_options() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Frontend");

        EntityExchangeResult<TaskCustomFieldOptionResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_TAGS_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldOptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_TAGS_FIELD_ID);
        assertThat(activeOptions)
                .extracting(TaskCustomFieldOptionDto::getLabel)
                .containsExactly("Backend", "Frontend");
        String createdOptionId = result.getResponseBody().getTaskCustomFieldOptionDto().getTaskCustomFieldOptionId();
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, createdOptionId, "TASK_CUSTOM_FIELD_OPTION_INITIALIZED");
        assertThat(activity)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("new_state", "Frontend");
    }

    @Test
    void should_refuse_option_with_label_taken_ignoring_case() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("HIGH");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(OPTION_LABEL_TAKEN_ERROR_CODE);
    }

    @Test
    void should_allow_option_with_label_of_deleted_option() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Old");

        EntityExchangeResult<TaskCustomFieldOptionResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldOptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getResponseBody().getTaskCustomFieldOptionDto().getOrder()).isEqualTo(2);
    }

    @Test
    void should_refuse_option_for_field_that_is_not_select() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Acme");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", WORKSPACE_TEXT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(SETTING_NOT_FOR_TYPE_ERROR_CODE);
    }

    @Test
    void should_refuse_option_with_invalid_color() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Medium");
        request.setColor("orange");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_COLOR_ERROR_CODE);
    }

    @Test
    void should_update_option_label_and_clear_color() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Urgent");

        EntityExchangeResult<TaskCustomFieldOptionResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option/{taskCustomFieldOptionId}", PROJECT_SELECT_FIELD_ID, HIGH_OPTION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskCustomFieldOptionResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_SELECT_FIELD_ID);
        assertThat(activeOptions)
                .extracting(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId, TaskCustomFieldOptionDto::getLabel, TaskCustomFieldOptionDto::getColor)
                .containsExactly(tuple(HIGH_OPTION_ID, "Urgent", null), tuple(LOW_OPTION_ID, "Low", null));
        Map<String, Object> labelActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, HIGH_OPTION_ID, "TASK_CUSTOM_FIELD_OPTION_LABEL_CHANGED");
        assertThat(labelActivity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("old_state", "High")
                .containsEntry("new_state", "Urgent");
        Map<String, Object> colorActivity = jdbcTemplate.queryForMap(ACTIVITY_SQL, HIGH_OPTION_ID, "TASK_CUSTOM_FIELD_OPTION_COLOR_CHANGED");
        assertThat(colorActivity)
                .containsEntry("old_state", "E03131")
                .containsEntry("new_state", null);
    }

    @Test
    void should_refuse_option_update_when_option_belongs_to_another_field() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Urgent");

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option/{taskCustomFieldOptionId}", PROJECT_SELECT_FIELD_ID, BACKEND_OPTION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_TAGS_FIELD_ID);
        assertThat(activeOptions)
                .extracting(TaskCustomFieldOptionDto::getLabel)
                .containsExactly("Backend");
    }

    @Test
    void should_remove_option_and_keep_task_values_that_use_it() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option/{taskCustomFieldOptionId}", PROJECT_SELECT_FIELD_ID, HIGH_OPTION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> removeUsedOptionResult = restTestClient.delete()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option/{taskCustomFieldOptionId}", PROJECT_SELECT_FIELD_ID, LOW_OPTION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(removeUsedOptionResult.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_SELECT_FIELD_ID);
        assertThat(activeOptions).isEmpty();
        TaskDto taskDto = retrieveTask();
        List<TaskCustomFieldValueDto> selectValues = taskDto.getCustomFieldsWithValues().stream()
                .filter(fieldWithValues -> PROJECT_SELECT_FIELD_ID.equals(fieldWithValues.getTaskCustomField().getTaskCustomFieldId()))
                .flatMap(fieldWithValues -> fieldWithValues.getValues().stream())
                .toList();
        assertThat(selectValues)
                .extracting(TaskCustomFieldValueDto::getOptionId)
                .containsExactly(LOW_OPTION_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, HIGH_OPTION_ID, "TASK_CUSTOM_FIELD_OPTION_REMOVED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID)
                .containsEntry("old_state", "High")
                .containsEntry("new_state", null);
        Integer activityCount = jdbcTemplate.queryForObject(ACTIVITY_COUNT_SQL, Integer.class);
        assertThat(activityCount).isEqualTo(2);
    }

    @Test
    void should_close_option_order_gap_after_option_removal() {
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        request.setLabel("Medium");
        restTestClient.post()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectStatus()
                .isCreated();

        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/option/{taskCustomFieldOptionId}", PROJECT_SELECT_FIELD_ID, HIGH_OPTION_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_SELECT_FIELD_ID);
        assertThat(activeOptions)
                .extracting(TaskCustomFieldOptionDto::getLabel, TaskCustomFieldOptionDto::getOrder)
                .containsExactly(tuple("Low", 0), tuple("Medium", 1));
    }

    @Test
    void should_reorder_options_of_field() {
        TaskCustomFieldOptionReorderRequest request = new TaskCustomFieldOptionReorderRequest();
        List<String> orderedOptionIds = List.of(LOW_OPTION_ID, HIGH_OPTION_ID);
        request.setOrderedTaskCustomFieldOptionIds(orderedOptionIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/reorder-options", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TaskCustomFieldOptionDto> activeOptions = retrieveActiveOptionsOf(PROJECT_SELECT_FIELD_ID);
        assertThat(activeOptions)
                .extracting(TaskCustomFieldOptionDto::getTaskCustomFieldOptionId, TaskCustomFieldOptionDto::getOrder)
                .containsExactly(tuple(LOW_OPTION_ID, 0), tuple(HIGH_OPTION_ID, 1));
        Map<String, Object> activity = jdbcTemplate.queryForMap(ACTIVITY_SQL, PROJECT_SELECT_FIELD_ID, "TASK_CUSTOM_FIELD_OPTION_ORDER_CHANGED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + OWNER_ACCOUNT_ID)
                .containsEntry("project_id", PROJECT_ID);
    }

    @Test
    void should_refuse_option_reorder_when_list_has_duplicates() {
        TaskCustomFieldOptionReorderRequest request = new TaskCustomFieldOptionReorderRequest();
        List<String> orderedOptionIds = List.of(LOW_OPTION_ID, HIGH_OPTION_ID, LOW_OPTION_ID);
        request.setOrderedTaskCustomFieldOptionIds(orderedOptionIds);

        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(CUSTOM_FIELD_BASE_URL + "/{taskCustomFieldId}/reorder-options", PROJECT_SELECT_FIELD_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(OPTION_REORDER_LIST_MISMATCH_ERROR_CODE);
    }

    private List<TaskCustomFieldDto> retrieveWorkspaceAndProjectFields() {
        EntityExchangeResult<TaskCustomFieldListingResponse> result = restTestClient.get()
                .uri(CUSTOM_FIELD_BASE_URL + "/project/{projectId}/workspace-and-project-fields", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskCustomFieldListingResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody().getTaskCustomFieldDtoList();
    }

    private List<TaskCustomFieldDto> retrieveWorkspaceFieldsOnly() {
        EntityExchangeResult<TaskCustomFieldListingResponse> result = restTestClient.get()
                .uri(CUSTOM_FIELD_BASE_URL + "/workspace/{workspaceId}/workspace-fields-only", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TaskCustomFieldListingResponse.class)
                .returnResult();
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody().getTaskCustomFieldDtoList();
    }

    private List<TaskCustomFieldOptionDto> retrieveActiveOptionsOf(String taskCustomFieldId) {
        List<TaskCustomFieldDto> fields = retrieveWorkspaceAndProjectFields();
        return fields.stream()
                .filter(field -> taskCustomFieldId.equals(field.getTaskCustomFieldId()))
                .findFirst()
                .map(TaskCustomFieldDto::getActiveOptions)
                .orElseThrow();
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
}
