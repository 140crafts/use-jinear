package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpActivityViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.workspace.WorkspaceActivityFilterManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpActivityView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListActivityToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceActivityFilterManager workspaceActivityFilterManager;

    private ListActivityTool listActivityTool;

    @BeforeEach
    void setUp() {
        listActivityTool = new ListActivityTool(workspaceActivityFilterManager, new McpActivityViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = listActivityTool.definition();

        assertThat(definition.getName()).isEqualTo("list_activity");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_filter_activities_with_the_given_projects_tasks_and_paging() {
        WorkspaceActivityDto activity = new WorkspaceActivityDto();
        activity.setWorkspaceActivityId("activity-1");
        activity.setType(WorkspaceActivityType.EDIT_TASK_TITLE);
        activity.setTaskId("task-1");
        activity.setOldState("Old");
        activity.setNewState("New");
        WorkspaceActivityListResponse response = new WorkspaceActivityListResponse();
        response.setWorkspaceActivityDtoPageDto(new PageDto<>(new PageImpl<>(List.of(activity))));
        when(workspaceActivityFilterManager.filterActivities(any(WorkspaceActivityFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectIds":["project-1"],"taskIds":["task-1"],"page":1,"pageSize":25}
                """);

        McpToolResult result = listActivityTool.call(context, arguments);

        ArgumentCaptor<WorkspaceActivityFilterRequest> requestCaptor = ArgumentCaptor.forClass(WorkspaceActivityFilterRequest.class);
        verify(workspaceActivityFilterManager).filterActivities(requestCaptor.capture());
        WorkspaceActivityFilterRequest request = requestCaptor.getValue();
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getProjectIdList()).containsExactly("project-1");
        assertThat(request.getTaskIds()).containsExactly("task-1");
        assertThat(request.getPage()).isEqualTo(1);
        assertThat(request.getSize()).isEqualTo(25);
        McpActivityView view = ((McpPageView<McpActivityView>) result.getStructuredContent()).getItems().getFirst();
        assertThat(view.getActivityId()).isEqualTo("activity-1");
        assertThat(view.getType()).isEqualTo("EDIT_TASK_TITLE");
        assertThat(view.getOldValue()).isEqualTo("Old");
        assertThat(view.getNewValue()).isEqualTo("New");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_use_twenty_per_page_when_no_page_size_is_given() {
        WorkspaceActivityListResponse response = new WorkspaceActivityListResponse();
        response.setWorkspaceActivityDtoPageDto(new PageDto<>(new PageImpl<>(List.of())));
        when(workspaceActivityFilterManager.filterActivities(any(WorkspaceActivityFilterRequest.class))).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        listActivityTool.call(context, arguments);

        ArgumentCaptor<WorkspaceActivityFilterRequest> requestCaptor = ArgumentCaptor.forClass(WorkspaceActivityFilterRequest.class);
        verify(workspaceActivityFilterManager).filterActivities(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getPage()).isZero();
        assertThat(requestCaptor.getValue().getSize()).isEqualTo(20);
    }

    @Test
    void should_throw_mcp_tool_exception_when_page_size_is_above_the_ceiling() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","pageSize":26}
                """);

        assertThatThrownBy(() -> listActivityTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.page-size");
                    assertThat(exception.getArguments()).containsExactly("25");
                });

        verifyNoInteractions(workspaceActivityFilterManager);
    }
}
