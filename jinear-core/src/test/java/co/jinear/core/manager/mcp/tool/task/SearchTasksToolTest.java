package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskSearchManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpTaskView;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.task.TaskSearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchTasksToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TaskSearchManager taskSearchManager;

    private SearchTasksTool searchTasksTool;

    @BeforeEach
    void setUp() {
        searchTasksTool = new SearchTasksTool(taskSearchManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = searchTasksTool.definition();

        assertThat(definition.getName()).isEqualTo("search_tasks");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_search_the_workspace_with_query_projects_and_page() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setTitle("Release plan");
        TaskSearchResponse response = new TaskSearchResponse();
        response.setResult(new PageDto<>(new PageImpl<>(List.of(task))));
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), anyInt())).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","query":"release","projectIds":["project-1"],"page":2}
                """);

        McpToolResult result = searchTasksTool.call(context, arguments);

        ArgumentCaptor<TaskSearchRequest> requestCaptor = ArgumentCaptor.forClass(TaskSearchRequest.class);
        verify(taskSearchManager).searchTask(requestCaptor.capture(), eq(2));
        TaskSearchRequest request = requestCaptor.getValue();
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getQuery()).isEqualTo("release");
        assertThat(request.getProjectIdList()).containsExactly("project-1");
        McpPageView<McpTaskView> view = (McpPageView<McpTaskView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpTaskView::getTitle).containsExactly("Release plan");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_search_every_project_when_project_ids_are_empty() {
        TaskSearchResponse response = new TaskSearchResponse();
        response.setResult(new PageDto<>(new PageImpl<>(List.of())));
        when(taskSearchManager.searchTask(any(TaskSearchRequest.class), anyInt())).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","query":"release","projectIds":[]}
                """);

        searchTasksTool.call(context, arguments);

        ArgumentCaptor<TaskSearchRequest> requestCaptor = ArgumentCaptor.forClass(TaskSearchRequest.class);
        verify(taskSearchManager).searchTask(requestCaptor.capture(), eq(0));
        assertThat(requestCaptor.getValue().getProjectIdList()).isNull();
    }

    @Test
    void should_throw_mcp_tool_exception_when_query_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        assertThatThrownBy(() -> searchTasksTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("query");
                });

        verifyNoInteractions(taskSearchManager);
    }
}
