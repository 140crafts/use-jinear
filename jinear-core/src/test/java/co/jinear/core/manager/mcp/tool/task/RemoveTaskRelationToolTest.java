package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.task.TaskRelationManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskRelationAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RemoveTaskRelationToolTest extends BaseTest {

    private static final String TASK_RELATION_ID = "rel-1";

    @Mock
    private TaskRelationManager taskRelationManager;

    private RemoveTaskRelationTool removeTaskRelationTool;

    @BeforeEach
    void setUp() {
        removeTaskRelationTool = new RemoveTaskRelationTool(taskRelationManager);
    }

    @Test
    void should_declare_an_idempotent_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = removeTaskRelationTool.definition();

        assertThat(definition.getName()).isEqualTo("remove_task_relation");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_delete_relation_and_acknowledge_it() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskRelationId":"rel-1"}
                """);

        McpToolResult result = removeTaskRelationTool.call(context, arguments);

        verify(taskRelationManager).deleteTaskRelation(TASK_RELATION_ID);
        McpTaskRelationAcknowledgementView view = (McpTaskRelationAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskRelationId()).isEqualTo(TASK_RELATION_ID);
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_relation_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> removeTaskRelationTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskRelationId");
                });

        verifyNoInteractions(taskRelationManager);
    }
}
