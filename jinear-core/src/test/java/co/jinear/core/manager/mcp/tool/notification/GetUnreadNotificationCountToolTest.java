package co.jinear.core.manager.mcp.tool.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.notification.NotificationEventListingManager;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpUnreadNotificationCountView;
import co.jinear.core.model.response.notification.RetrieveUnreadNotificationEventCountResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GetUnreadNotificationCountToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private NotificationEventListingManager notificationEventListingManager;

    private GetUnreadNotificationCountTool getUnreadNotificationCountTool;

    @BeforeEach
    void setUp() {
        getUnreadNotificationCountTool = new GetUnreadNotificationCountTool(notificationEventListingManager);
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_tasks_read_scope() {
        McpToolDefinition definition = getUnreadNotificationCountTool.definition();

        assertThat(definition.getName()).isEqualTo("get_unread_notification_count");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    void should_return_the_unread_count_of_the_workspace() {
        RetrieveUnreadNotificationEventCountResponse response = new RetrieveUnreadNotificationEventCountResponse();
        response.setUnreadNotificationCount(7L);
        when(notificationEventListingManager.retrieveUnreadNotificationCount(WORKSPACE_ID)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1"}
                """);

        McpToolResult result = getUnreadNotificationCountTool.call(context, arguments);

        McpUnreadNotificationCountView view = (McpUnreadNotificationCountView) result.getStructuredContent();
        assertThat(view.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(view.getUnreadCount()).isEqualTo(7L);
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> getUnreadNotificationCountTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(notificationEventListingManager);
    }
}
