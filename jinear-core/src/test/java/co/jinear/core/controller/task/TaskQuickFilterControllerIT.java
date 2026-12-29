package co.jinear.core.controller.task;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterCustomFieldFilterDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldFilterRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterCriteriaRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterCustomFieldFilterRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterInitializeRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.quickfilter.TaskQuickFilterListingResponse;
import co.jinear.core.model.response.task.quickfilter.TaskQuickFilterResponse;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterOperationService;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/task_custom_field_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/task_custom_field_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TaskQuickFilterControllerIT extends BaseIT {

    private static final String BASE_URL = "/v1/task/quick-filter";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String TASK_ID = "it-cf-task";
    private static final String SELECT_FIELD_ID = "it-cf-project-select";
    private static final String DATE_FIELD_ID = "it-cf-ws-date";
    private static final String NUMBER_FIELD_ID = "it-cf-ws-number";
    private static final String CHECKBOX_FIELD_ID = "it-cf-project-checkbox";
    private static final String FIELD_NOT_AVAILABLE_ERROR_CODE = "21301";
    private static final String VALUE_NOT_IN_PROJECT_ERROR_CODE = "22007";
    private static final String DEFAULT_CANNOT_BE_CHANGED_ERROR_CODE = "22008";

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TaskQuickFilterOperationService taskQuickFilterOperationService;

    @Test
    void should_save_a_quick_filter_and_show_it_to_every_project_member() {
        TaskQuickFilterCustomFieldFilterRequest selectFilter = new TaskQuickFilterCustomFieldFilterRequest();
        selectFilter.setTaskCustomFieldId(SELECT_FIELD_ID);
        selectFilter.setOptionIds(List.of("it-cf-option-high"));
        TaskQuickFilterCustomFieldFilterRequest numberFilter = new TaskQuickFilterCustomFieldFilterRequest();
        numberFilter.setTaskCustomFieldId(NUMBER_FIELD_ID);
        numberFilter.setNumberFrom(new BigDecimal("1.5"));
        TaskQuickFilterCriteriaRequest criteria = new TaskQuickFilterCriteriaRequest();
        criteria.setAssigneeIds(List.of(MEMBER_ACCOUNT_ID));
        criteria.setAssigneesIncludeCurrentAccount(true);
        criteria.setWorkflowStatusIds(List.of("it-status-started"));
        criteria.setRelativeTimespan(TaskQuickFilterRelativeTimespan.THIS_WEEK);
        criteria.setCustomFieldFilters(List.of(selectFilter, numberFilter));

        EntityExchangeResult<TaskQuickFilterResponse> result = initialize(OWNER_ACCOUNT_ID, "Urgent", criteria);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<TaskQuickFilterDto> listedForMember = list(MEMBER_ACCOUNT_ID).getResponseBody().getTaskQuickFilterDtoList();
        assertThat(listedForMember).hasSize(1);
        TaskQuickFilterDto listed = listedForMember.getFirst();
        assertThat(listed.getName()).isEqualTo("Urgent");
        assertThat(listed.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(listed.getCriteria().getAssigneeIds()).containsExactly(MEMBER_ACCOUNT_ID);
        assertThat(listed.getCriteria().getAssigneesIncludeCurrentAccount()).isTrue();
        assertThat(listed.getCriteria().getWorkflowStatusIds()).containsExactly("it-status-started");
        assertThat(listed.getCriteria().getRelativeTimespan()).isEqualTo(TaskQuickFilterRelativeTimespan.THIS_WEEK);
        assertThat(listed.getCriteria().getCustomFieldFilters())
                .extracting(TaskQuickFilterCustomFieldFilterDto::getTaskCustomFieldId)
                .containsExactlyInAnyOrder(SELECT_FIELD_ID, NUMBER_FIELD_ID);
        assertThat(listed.getCriteria().getCustomFieldFilters())
                .flatExtracting(TaskQuickFilterCustomFieldFilterDto::getOptionIds)
                .containsExactly("it-cf-option-high");
        assertThat(listed.getCriteria().getCustomFieldFilters())
                .anySatisfy(customFieldFilter -> assertThat(customFieldFilter.getNumberFrom()).isEqualByComparingTo("1.5"));
        assertThat(countActivities("TASK_QUICK_FILTER_INITIALIZED", listed.getTaskQuickFilterId())).isEqualTo(1);
    }

    @Test
    void should_rename_replace_criteria_reorder_and_remove() {
        String firstId = initializeAndRetrieveId("First");
        String secondId = initializeAndRetrieveId("Second");
        String thirdId = initializeAndRetrieveId("Third");
        TaskQuickFilterNameUpdateRequest nameUpdateRequest = new TaskQuickFilterNameUpdateRequest();
        nameUpdateRequest.setName("Renamed");
        TaskQuickFilterCriteriaRequest criteriaRequest = new TaskQuickFilterCriteriaRequest();
        criteriaRequest.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.BACKLOG));

        EntityExchangeResult<TaskQuickFilterResponse> renameResult = put(OWNER_ACCOUNT_ID, "/%s/name".formatted(firstId), nameUpdateRequest);
        EntityExchangeResult<TaskQuickFilterResponse> criteriaResult = put(OWNER_ACCOUNT_ID, "/%s/criteria".formatted(firstId), criteriaRequest);
        HttpStatus orderStatus = changeOrder(OWNER_ACCOUNT_ID, thirdId, 0);
        HttpStatus removeStatus = remove(OWNER_ACCOUNT_ID, secondId);

        assertThat(renameResult.getResponseBody().getTaskQuickFilterDto().getName()).isEqualTo("Renamed");
        assertThat(criteriaResult.getResponseBody().getTaskQuickFilterDto().getCriteria().getWorkflowStateGroups()).containsExactly(ProjectWorkflowStateGroup.BACKLOG);
        assertThat(criteriaResult.getResponseBody().getTaskQuickFilterDto().getCriteria().getAssigneesIncludeCurrentAccount()).isFalse();
        assertThat(orderStatus).isEqualTo(HttpStatus.OK);
        assertThat(removeStatus).isEqualTo(HttpStatus.OK);
        List<TaskQuickFilterDto> listed = list(MEMBER_ACCOUNT_ID).getResponseBody().getTaskQuickFilterDtoList();
        assertThat(listed).extracting(TaskQuickFilterDto::getName).containsExactly("Third", "Renamed");
        assertThat(listed).extracting(TaskQuickFilterDto::getOrder).containsExactly(0, 1);
    }

    @Test
    void should_hide_and_reorder_default_quick_filter_but_refuse_to_change_or_remove_it() {
        taskQuickFilterOperationService.initializeDefaultQuickFiltersOfNewProject(WORKSPACE_ID, PROJECT_ID);
        String thisWeekId = list(OWNER_ACCOUNT_ID).getResponseBody().getTaskQuickFilterDtoList().getFirst().getTaskQuickFilterId();
        TaskQuickFilterNameUpdateRequest nameUpdateRequest = new TaskQuickFilterNameUpdateRequest();
        nameUpdateRequest.setName("Sprint");

        EntityExchangeResult<TaskQuickFilterResponse> renameResult = put(OWNER_ACCOUNT_ID, "/%s/name".formatted(thisWeekId), nameUpdateRequest);
        EntityExchangeResult<TaskQuickFilterResponse> criteriaResult = put(OWNER_ACCOUNT_ID, "/%s/criteria".formatted(thisWeekId), assignedToCurrentAccount());
        HttpStatus removeStatus = remove(OWNER_ACCOUNT_ID, thisWeekId);
        EntityExchangeResult<TaskQuickFilterResponse> hideResult = updateIsHidden(OWNER_ACCOUNT_ID, thisWeekId, true);
        HttpStatus orderStatus = changeOrder(OWNER_ACCOUNT_ID, thisWeekId, 5);

        assertThat(renameResult.getResponseBody().getErrorCode()).isEqualTo(DEFAULT_CANNOT_BE_CHANGED_ERROR_CODE);
        assertThat(criteriaResult.getResponseBody().getErrorCode()).isEqualTo(DEFAULT_CANNOT_BE_CHANGED_ERROR_CODE);
        assertThat(removeStatus.is4xxClientError()).isTrue();
        assertThat(hideResult.getResponseBody().getTaskQuickFilterDto().getIsHidden()).isTrue();
        assertThat(orderStatus).isEqualTo(HttpStatus.OK);
        List<TaskQuickFilterDto> listed = list(MEMBER_ACCOUNT_ID).getResponseBody().getTaskQuickFilterDtoList();
        assertThat(listed)
                .extracting(TaskQuickFilterDto::getQuickFilterType, TaskQuickFilterDto::getIsHidden)
                .containsExactly(
                        tuple(TaskQuickFilterType.THIS_MONTH, false),
                        tuple(TaskQuickFilterType.ACTIVE, false),
                        tuple(TaskQuickFilterType.UNDONE, false),
                        tuple(TaskQuickFilterType.BACKLOG, false),
                        tuple(TaskQuickFilterType.ARCHIVED, false),
                        tuple(TaskQuickFilterType.THIS_WEEK, true));
        assertThat(countActivities("TASK_QUICK_FILTER_IS_HIDDEN_CHANGED", thisWeekId)).isEqualTo(1);
    }

    @Test
    void should_refuse_changes_of_project_member_who_is_not_an_admin() {
        String quickFilterId = initializeAndRetrieveId("First");

        assertThat(initialize(MEMBER_ACCOUNT_ID, "Mine", assignedToCurrentAccount()).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(updateIsHidden(MEMBER_ACCOUNT_ID, quickFilterId, true).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(changeOrder(MEMBER_ACCOUNT_ID, quickFilterId, 0)).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(remove(MEMBER_ACCOUNT_ID, quickFilterId)).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(list(OWNER_ACCOUNT_ID).getResponseBody().getTaskQuickFilterDtoList()).hasSize(1);
    }

    @Test
    void should_let_project_admin_who_is_not_a_workspace_admin_save_a_quick_filter() {
        jdbcTemplate.update("update project_member set role = 0 where project_member_id = 'it-project-member-member'");

        assertThat(initialize(MEMBER_ACCOUNT_ID, "Mine", assignedToCurrentAccount()).getStatus()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void should_refuse_account_without_project_access() {
        String quickFilterId = initializeAndRetrieveId("First");

        assertThat(list(OUTSIDER_ACCOUNT_ID).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(remove(OUTSIDER_ACCOUNT_ID, quickFilterId)).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_person_who_is_not_in_project() {
        TaskQuickFilterCriteriaRequest criteria = new TaskQuickFilterCriteriaRequest();
        criteria.setAssigneeIds(List.of(OUTSIDER_ACCOUNT_ID));

        EntityExchangeResult<TaskQuickFilterResponse> result = initialize(OWNER_ACCOUNT_ID, "Outsider", criteria);

        assertThat(result.getStatus().is4xxClientError()).isTrue();
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(VALUE_NOT_IN_PROJECT_ERROR_CODE);
    }

    @Test
    void should_filter_tasks_by_custom_fields_of_requested_project() {
        TaskCustomFieldFilterRequest lowPriority = new TaskCustomFieldFilterRequest();
        lowPriority.setTaskCustomFieldId(SELECT_FIELD_ID);
        lowPriority.setOptionIds(List.of("it-cf-option-low"));
        TaskCustomFieldFilterRequest highPriority = new TaskCustomFieldFilterRequest();
        highPriority.setTaskCustomFieldId(SELECT_FIELD_ID);
        highPriority.setOptionIds(List.of("it-cf-option-high"));
        TaskCustomFieldFilterRequest notApproved = new TaskCustomFieldFilterRequest();
        notApproved.setTaskCustomFieldId(CHECKBOX_FIELD_ID);
        notApproved.setBooleanValue(false);

        assertThat(filterTaskIds(List.of(PROJECT_ID), lowPriority, notApproved)).containsExactly(TASK_ID);
        assertThat(filterTaskIds(List.of(PROJECT_ID), highPriority)).isEmpty();
    }

    @Test
    void should_filter_tasks_of_all_projects_by_workspace_field_but_not_by_project_field() {
        TaskCustomFieldFilterRequest launchedInMarch = new TaskCustomFieldFilterRequest();
        launchedInMarch.setTaskCustomFieldId(DATE_FIELD_ID);
        launchedInMarch.setDateFrom(LocalDate.of(2026, 3, 1));
        launchedInMarch.setDateTo(LocalDate.of(2026, 3, 31));
        TaskCustomFieldFilterRequest lowPriority = new TaskCustomFieldFilterRequest();
        lowPriority.setTaskCustomFieldId(SELECT_FIELD_ID);
        lowPriority.setOptionIds(List.of("it-cf-option-low"));

        assertThat(filterTaskIds(null, launchedInMarch)).containsExactly(TASK_ID);
        EntityExchangeResult<TaskPageResponse> refused = filterTasks(null, lowPriority);
        assertThat(refused.getStatus().is4xxClientError()).isTrue();
        assertThat(refused.getResponseBody().getErrorCode()).isEqualTo(FIELD_NOT_AVAILABLE_ERROR_CODE);
    }

    private TaskQuickFilterCriteriaRequest assignedToCurrentAccount() {
        TaskQuickFilterCriteriaRequest criteria = new TaskQuickFilterCriteriaRequest();
        criteria.setAssigneesIncludeCurrentAccount(true);
        return criteria;
    }

    private String initializeAndRetrieveId(String name) {
        return initialize(OWNER_ACCOUNT_ID, name, assignedToCurrentAccount())
                .getResponseBody()
                .getTaskQuickFilterDto()
                .getTaskQuickFilterId();
    }

    private EntityExchangeResult<TaskQuickFilterResponse> initialize(String accountId, String name, TaskQuickFilterCriteriaRequest criteria) {
        TaskQuickFilterInitializeRequest request = new TaskQuickFilterInitializeRequest();
        request.setName(name);
        request.setCriteria(criteria);
        return restTestClient.post()
                .uri(BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(TaskQuickFilterResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<TaskQuickFilterListingResponse> list(String accountId) {
        return restTestClient.get()
                .uri(BASE_URL + "/project/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(TaskQuickFilterListingResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<TaskQuickFilterResponse> put(String accountId, String path, Object request) {
        return restTestClient.put()
                .uri(BASE_URL + path)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(TaskQuickFilterResponse.class)
                .returnResult();
    }

    private HttpStatus changeOrder(String accountId, String taskQuickFilterId, int newOrder) {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(BASE_URL + "/{taskQuickFilterId}/change-order?newOrder={newOrder}", taskQuickFilterId, newOrder)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        return HttpStatus.valueOf(result.getStatus().value());
    }

    private EntityExchangeResult<TaskQuickFilterResponse> updateIsHidden(String accountId, String taskQuickFilterId, boolean isHidden) {
        return restTestClient.put()
                .uri(BASE_URL + "/{taskQuickFilterId}/hidden?isHidden={isHidden}", taskQuickFilterId, isHidden)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(TaskQuickFilterResponse.class)
                .returnResult();
    }

    private HttpStatus remove(String accountId, String taskQuickFilterId) {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(BASE_URL + "/{taskQuickFilterId}", taskQuickFilterId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        return HttpStatus.valueOf(result.getStatus().value());
    }

    private List<String> filterTaskIds(List<String> projectIds, TaskCustomFieldFilterRequest... customFieldFilters) {
        EntityExchangeResult<TaskPageResponse> result = filterTasks(projectIds, customFieldFilters);
        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        return result.getResponseBody()
                .getTaskPage()
                .getContent()
                .stream()
                .map(TaskDto::getTaskId)
                .toList();
    }

    private EntityExchangeResult<TaskPageResponse> filterTasks(List<String> projectIds, TaskCustomFieldFilterRequest... customFieldFilters) {
        TaskFilterRequest request = new TaskFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectIdList(projectIds);
        request.setCustomFieldFilters(List.of(customFieldFilters));
        return restTestClient.post()
                .uri("/v1/task/list/filter")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TaskPageResponse.class)
                .returnResult();
    }

    private int countActivities(String activityType, String relatedObjectId) {
        return jdbcTemplate.queryForObject("select count(*) from workspace_activity where activity_type = ? and related_object_id = ?", Integer.class, activityType, relatedObjectId);
    }

    @Getter
    @Setter
    private static class TaskPageResponse extends BaseResponse {

        @JsonProperty("data")
        private TaskPage taskPage;
    }

    @Getter
    @Setter
    private static class TaskPage {

        private List<TaskDto> content;
    }
}
