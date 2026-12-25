package co.jinear.core.manager.mcp.tool.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.notification.NotificationEventListingManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.notification.NotificationEventDto;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpNotificationView;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.response.notification.NotificationEventListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListNotificationsToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private NotificationEventListingManager notificationEventListingManager;

    private ListNotificationsTool listNotificationsTool;

    @BeforeEach
    void setUp() {
        listNotificationsTool = new ListNotificationsTool(notificationEventListingManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_because_listing_marks_notifications_as_read() {
        McpToolDefinition definition = listNotificationsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_notifications");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
        assertThat(definition.getAnnotations().isIdempotentHint()).isTrue();
    }

    @Test
    void should_use_the_project_listing_when_a_project_is_given() {
        NotificationEventListingResponse response = new NotificationEventListingResponse();
        response.setEventDtoPage(new PageDto<>(Page.empty()));
        when(notificationEventListingManager.retrieveProjectNotifications(WORKSPACE_ID, PROJECT_ID, 0)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1"}
                """);

        listNotificationsTool.call(context, arguments);

        verify(notificationEventListingManager).retrieveProjectNotifications(WORKSPACE_ID, PROJECT_ID, 0);
        verify(notificationEventListingManager, never()).retrieveNotifications(anyString(), anyInt());
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_use_the_workspace_listing_when_no_project_is_given() {
        NotificationEventDto notificationEventDto = new NotificationEventDto();
        notificationEventDto.setNotificationEventId("notification-1");
        notificationEventDto.setNotificationType(NotificationType.TASK_REMINDER);
        notificationEventDto.setTitle("Reminder");
        notificationEventDto.setText("Ship the release");
        notificationEventDto.setLaunchUrl("https://app.jinear.test/jinear-it/task/JIT-1");
        notificationEventDto.setIsRead(Boolean.FALSE);
        notificationEventDto.setCreatedDate(Date.from(Instant.parse("2026-12-01T08:00:00Z")));
        NotificationEventListingResponse response = new NotificationEventListingResponse();
        response.setEventDtoPage(new PageDto<>(new PageImpl<>(List.of(notificationEventDto))));
        when(notificationEventListingManager.retrieveNotifications(WORKSPACE_ID, 1)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","page":1}
                """);

        McpToolResult result = listNotificationsTool.call(context, arguments);

        verify(notificationEventListingManager, never()).retrieveProjectNotifications(anyString(), anyString(), anyInt());
        McpPageView<McpNotificationView> view = (McpPageView<McpNotificationView>) result.getStructuredContent();
        McpNotificationView notification = view.getItems().getFirst();
        assertThat(notification.getNotificationId()).isEqualTo("notification-1");
        assertThat(notification.getType()).isEqualTo("TASK_REMINDER");
        assertThat(notification.getTitle()).isEqualTo("Reminder");
        assertThat(notification.getText()).isEqualTo("Ship the release");
        assertThat(notification.getUrl()).isEqualTo("https://app.jinear.test/jinear-it/task/JIT-1");
        assertThat(notification.getRead()).isFalse();
        assertThat(notification.getCreatedAt()).isEqualTo("2026-12-01T08:00:00Z");
    }

    @Test
    void should_throw_mcp_tool_exception_when_workspace_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listNotificationsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("workspaceId");
                });

        verifyNoInteractions(notificationEventListingManager);
    }
}
