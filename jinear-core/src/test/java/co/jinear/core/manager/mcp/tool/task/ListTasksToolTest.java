package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.converter.task.TaskFilterRequestConverter;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskListingManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpTaskView;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldFilterRequest;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.validator.task.TaskCustomFieldFilterValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTasksToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "w";

    @Mock
    private TaskListingManager taskListingManager;

    @Mock
    private SessionInfoService sessionInfoService;

    @Mock
    private WorkspaceValidator workspaceValidator;

    @Mock
    private TaskListingService taskListingService;

    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    @Mock
    private TaskFilterRequestConverter taskFilterRequestConverter;

    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    @Mock
    private TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;

    private McpProperties mcpProperties;

    private ListTasksTool listTasksTool;

    private ListTasksTool listTasksToolOverRealManager;

    @BeforeEach
    void setUp() {
        mcpProperties = new McpProperties();
        mcpProperties.setMaxPageSize(50);
        McpViewConverter mcpViewConverter = new McpViewConverter();
        listTasksTool = new ListTasksTool(taskListingManager, mcpProperties, mcpViewConverter);
        TaskListingManager realTaskListingManager = new TaskListingManager(sessionInfoService, workspaceValidator,
                taskListingService, projectMemberRetrieveService, taskFilterRequestConverter,
                taskProjectVisibilityMaskService, taskCustomFieldFilterValidator);
        listTasksToolOverRealManager = new ListTasksTool(realTaskListingManager, mcpProperties, mcpViewConverter);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = listTasksTool.definition();

        assertThat(definition.getName()).isEqualTo("list_tasks");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_publish_the_configured_page_size_ceiling() {
        mcpProperties.setMaxPageSize(120);

        McpSchemaNode pageSize = listTasksTool.definition().getInputSchema().getProperties().get("pageSize");

        assertThat(pageSize.getMaximum()).isEqualTo(120);
    }

    @Test
    void should_publish_the_allowed_values_of_the_state_group_argument() {
        McpSchemaNode stateGroups = listTasksTool.definition().getInputSchema().getProperties().get("stateGroups");

        assertThat(stateGroups.getItems().getEnumValues())
                .containsExactly("BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED");
    }

    @Test
    void should_pass_the_board_topic_owner_and_sort_filters() {
        TaskListingPaginatedResponse response = response(Page.empty());
        when(taskListingManager.filterTasks(any(TaskFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","taskBoardIds":["b"],"topicIds":["t"],"ownerIds":["o"],"excludingProjectIds":["x"],"sort":"TASK_BOARD_ORDER"}
                """);

        listTasksTool.call(context, arguments);

        TaskFilterRequest request = sentRequest();
        assertThat(request.getTaskboardIds()).containsExactly("b");
        assertThat(request.getTopicIds()).containsExactly("t");
        assertThat(request.getOwnerIds()).containsExactly("o");
        assertThat(request.getExcludingProjectIdList()).containsExactly("x");
        assertThat(request.getSort()).isEqualTo(FilterSort.TASK_BOARD_ORDER);
    }

    @Test
    void should_pass_the_custom_field_filters() {
        TaskListingPaginatedResponse response = response(Page.empty());
        when(taskListingManager.filterTasks(any(TaskFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","customFieldFilters":[
                  {"fieldId":"select","optionIds":["high","low"],"accountIds":[]},
                  {"fieldId":"member","accountIds":["a"]},
                  {"fieldId":"checkbox","checked":false},
                  {"fieldId":"number","numberFrom":1.5,"numberTo":8},
                  {"fieldId":"date","dateFrom":"2026-12-01","dateTo":"2026-12-31"}]}
                """);

        listTasksTool.call(context, arguments);

        List<TaskCustomFieldFilterRequest> customFieldFilters = sentRequest().getCustomFieldFilters();
        assertThat(customFieldFilters)
                .extracting(TaskCustomFieldFilterRequest::getTaskCustomFieldId)
                .containsExactly("select", "member", "checkbox", "number", "date");
        assertThat(customFieldFilters.get(0).getOptionIds()).containsExactly("high", "low");
        assertThat(customFieldFilters.get(0).getAccountIds()).isNull();
        assertThat(customFieldFilters.get(1).getAccountIds()).containsExactly("a");
        assertThat(customFieldFilters.get(2).getBooleanValue()).isFalse();
        assertThat(customFieldFilters.get(3).getNumberFrom()).isEqualByComparingTo("1.5");
        assertThat(customFieldFilters.get(3).getNumberTo()).isEqualByComparingTo("8");
        assertThat(customFieldFilters.get(4).getDateFrom()).isEqualTo("2026-12-01");
        assertThat(customFieldFilters.get(4).getDateTo()).isEqualTo("2026-12-31");
    }

    @Test
    void should_keep_newest_first_when_no_sort_is_given() {
        TaskListingPaginatedResponse response = response(Page.empty());
        when(taskListingManager.filterTasks(any(TaskFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w"}
                """);

        listTasksTool.call(context, arguments);

        TaskFilterRequest request = sentRequest();
        assertThat(request.getSort()).isEqualTo(FilterSort.IDATE_DESC);
        assertThat(request.getTaskboardIds()).isNull();
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getPage()).isZero();
        assertThat(request.getSize()).isEqualTo(20);
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_pass_the_people_status_and_window_filters_and_return_the_page() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setTitle("Ship it");
        TaskListingPaginatedResponse response = response(new PageImpl<>(List.of(task)));
        when(taskListingManager.filterTasks(any(TaskFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","projectIds":["project-1"],"assigneeIds":["a"],"collaboratorIds":["c"],"workflowStatusIds":["s"],
                 "stateGroups":["STARTED"],"from":"2026-12-01","to":"2026-12-31T23:00:00Z","page":2,"pageSize":50,"topicIds":[]}
                """);

        McpToolResult result = listTasksTool.call(context, arguments);

        TaskFilterRequest request = sentRequest();
        assertThat(request.getProjectIdList()).containsExactly("project-1");
        assertThat(request.getAssigneeIds()).containsExactly("a");
        assertThat(request.getCollaboratorIds()).containsExactly("c");
        assertThat(request.getWorkflowStatusIdList()).containsExactly("s");
        assertThat(request.getWorkflowStateGroups()).containsExactly(ProjectWorkflowStateGroup.STARTED);
        assertThat(request.getTimespanStart().toInstant()).isEqualTo(Instant.parse("2026-12-01T00:00:00Z"));
        assertThat(request.getTimespanEnd().toInstant()).isEqualTo(Instant.parse("2026-12-31T23:00:00Z"));
        assertThat(request.getPage()).isEqualTo(2);
        assertThat(request.getSize()).isEqualTo(50);
        assertThat(request.getTopicIds()).isNull();
        McpPageView<McpTaskView> view = (McpPageView<McpTaskView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpTaskView::getTitle).containsExactly("Ship it");
    }

    @Test
    void should_throw_mcp_tool_exception_when_page_size_is_above_the_configured_ceiling() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"w","pageSize":51}
                """);

        assertThatThrownBy(() -> listTasksTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.page-size");
                    assertThat(exception.getArguments()).containsExactly("50");
                });

        verifyNoInteractions(taskListingManager);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void should_refuse_board_order_without_exactly_one_board_with_its_own_message(int boardCount) {
        String json = boardCount == 0
                ? "{\"workspaceId\":\"w\",\"sort\":\"TASK_BOARD_ORDER\"}"
                : "{\"workspaceId\":\"w\",\"sort\":\"TASK_BOARD_ORDER\",\"taskBoardIds\":[\"b1\",\"b2\"]}";
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments(json);

        assertThatThrownBy(() -> listTasksToolOverRealManager.call(context, arguments))
                .isInstanceOf(NotValidException.class)
                .hasMessage("task.filter.task-board-order-single-board");

        verifyNoInteractions(taskListingService);
    }

    private TaskListingPaginatedResponse response(Page<TaskDto> page) {
        TaskListingPaginatedResponse response = new TaskListingPaginatedResponse();
        response.setTaskDtoPage(new PageDto<>(page));
        return response;
    }

    private TaskFilterRequest sentRequest() {
        ArgumentCaptor<TaskFilterRequest> requestCaptor = ArgumentCaptor.forClass(TaskFilterRequest.class);
        verify(taskListingManager).filterTasks(requestCaptor.capture());
        return requestCaptor.getValue();
    }
}
