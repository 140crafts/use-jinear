package co.jinear.core.manager.mcp.tool.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.reminder.TaskReminderManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTaskReminderAcknowledgementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RemoveTaskReminderToolTest extends BaseTest {

    @Mock
    private TaskReminderManager taskReminderManager;

    private RemoveTaskReminderTool removeTaskReminderTool;

    @BeforeEach
    void setUp() {
        removeTaskReminderTool = new RemoveTaskReminderTool(taskReminderManager);
    }

    @Test
    void should_declare_a_destructive_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = removeTaskReminderTool.definition();

        assertThat(definition.getName()).isEqualTo("remove_task_reminder");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isDestructiveHint()).isTrue();
    }

    @Test
    void should_passivize_the_reminder() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"taskReminderId":"tr-start"}
                """);

        McpToolResult result = removeTaskReminderTool.call(context, arguments);

        verify(taskReminderManager).passivizeTaskReminder("tr-start");
        McpTaskReminderAcknowledgementView view = (McpTaskReminderAcknowledgementView) result.getStructuredContent();
        assertThat(view.getTaskReminderId()).isEqualTo("tr-start");
        assertThat(view.getOk()).isTrue();
    }

    @Test
    void should_throw_mcp_tool_exception_when_task_reminder_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> removeTaskReminderTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("taskReminderId");
                });

        verifyNoInteractions(taskReminderManager);
    }
}
