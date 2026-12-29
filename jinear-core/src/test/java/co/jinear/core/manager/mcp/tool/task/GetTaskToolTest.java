package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskRetrieveManager;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskDetailEnvelopeView;
import co.jinear.core.model.mcp.view.McpTaskDetailView;
import co.jinear.core.model.response.task.TaskResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetTaskToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TaskRetrieveManager taskRetrieveManager;

    private GetTaskTool getTaskTool;

    @BeforeEach
    void setUp() {
        getTaskTool = new GetTaskTool(taskRetrieveManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = getTaskTool.definition();

        assertThat(definition.getName()).isEqualTo("get_task");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_read_the_task_by_its_reference_and_return_its_detail() {
        ProjectDto project = new ProjectDto();
        project.setTag("ENG");
        ProjectWorkflowStatusDto status = new ProjectWorkflowStatusDto();
        status.setName("In progress");
        status.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        RichTextDto description = new RichTextDto();
        description.setValue("<p>Body</p>");
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId(WORKSPACE_ID);
        task.setTitle("Ship it");
        task.setProject(project);
        task.setProjectTagNo(12);
        task.setWorkflowStatusId("status-1");
        task.setWorkflowStatus(status);
        task.setDescription(description);
        TaskResponse response = new TaskResponse();
        response.setTaskDto(task);
        when(taskRetrieveManager.retrieveWithWorkspaceNameAndProjectTagNo("jinear-it", "ENG", 12)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceUsername":"jinear-it","projectTag":"ENG","taskNumber":12}
                """);

        McpToolResult result = getTaskTool.call(context, arguments);

        McpTaskDetailView view = ((McpTaskDetailEnvelopeView) result.getStructuredContent()).getTask();
        assertThat(view.getTaskId()).isEqualTo("task-1");
        assertThat(view.getTitle()).isEqualTo("Ship it");
        assertThat(view.getReference()).isEqualTo("ENG-12");
        assertThat(view.getWorkflowStatusName()).isEqualTo("In progress");
        assertThat(view.getWorkflowStateGroup()).isEqualTo("STARTED");
        assertThat(view.getDescription()).isEqualTo("<p>Body</p>");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_number_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceUsername":"jinear-it","projectTag":"ENG"}
                """);

        assertThatThrownBy(() -> getTaskTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskNumber");
                });

        verifyNoInteractions(taskRetrieveManager);
    }
}
