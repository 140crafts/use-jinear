package co.jinear.core.manager.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.notification.NotificationEventDto;
import co.jinear.core.model.response.notification.NotificationEventListingResponse;
import co.jinear.core.model.response.notification.RetrieveUnreadNotificationEventCountResponse;
import co.jinear.core.model.vo.notification.NotificationEventListingVo;
import co.jinear.core.model.vo.notification.ProjectNotificationEventListingVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.notification.NotificationEventListingService;
import co.jinear.core.service.notification.NotificationEventOperationService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotificationEventListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private NotificationEventListingService notificationEventListingService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotificationEventOperationService notificationEventOperationService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;

    private NotificationEventListingManager notificationEventListingManager;

    @BeforeEach
    void setUp() {
        notificationEventListingManager = new NotificationEventListingManager(
                sessionInfoService,
                notificationEventListingService,
                workspaceValidator,
                notificationEventOperationService,
                projectAccessValidator
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_retrieve_notifications_then_mark_workspace_notifications_as_read() {
        NotificationEventDto eventDto = new NotificationEventDto();
        when(notificationEventListingService.retrieveNotificationEvents(any(NotificationEventListingVo.class))).thenReturn(new PageImpl<>(List.of(eventDto)));

        NotificationEventListingResponse response = notificationEventListingManager.retrieveNotifications(WORKSPACE_ID, 2);

        ArgumentCaptor<NotificationEventListingVo> captor = ArgumentCaptor.forClass(NotificationEventListingVo.class);
        InOrder inOrder = inOrder(workspaceValidator, notificationEventListingService, notificationEventOperationService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notificationEventListingService).retrieveNotificationEvents(captor.capture());
        inOrder.verify(notificationEventOperationService).updateAllAsRead(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
        assertThat(captor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().getCurrentAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(captor.getValue().getPage()).isEqualTo(2);
        assertThat(response.getEventDtoPage().getContent()).containsExactly(eventDto);
    }

    @Test
    void should_retrieve_notifications_without_marking_them_as_read() {
        NotificationEventDto eventDto = new NotificationEventDto();
        when(notificationEventListingService.retrieveNotificationEvents(any(NotificationEventListingVo.class))).thenReturn(new PageImpl<>(List.of(eventDto)));

        NotificationEventListingResponse response = notificationEventListingManager.retrieveNotificationsWithoutMarkingAsRead(WORKSPACE_ID, 0);

        assertThat(response.getEventDtoPage().getContent()).containsExactly(eventDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verifyNoInteractions(notificationEventOperationService);
    }

    @Test
    void should_not_retrieve_notifications_when_account_is_not_in_workspace() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notificationEventListingManager.retrieveNotifications(WORKSPACE_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notificationEventListingService, notificationEventOperationService);
    }

    @Test
    void should_retrieve_project_notifications_after_project_access_check_then_mark_them_as_read() {
        NotificationEventDto eventDto = new NotificationEventDto();
        when(notificationEventListingService.retrieveProjectNotificationEvents(any(ProjectNotificationEventListingVo.class))).thenReturn(new PageImpl<>(List.of(eventDto)));

        NotificationEventListingResponse response = notificationEventListingManager.retrieveProjectNotifications(WORKSPACE_ID, PROJECT_ID, 1);

        ArgumentCaptor<ProjectNotificationEventListingVo> captor = ArgumentCaptor.forClass(ProjectNotificationEventListingVo.class);
        InOrder inOrder = inOrder(projectAccessValidator, notificationEventListingService, notificationEventOperationService);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(notificationEventListingService).retrieveProjectNotificationEvents(captor.capture());
        inOrder.verify(notificationEventOperationService).updateAllAsRead(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        inOrder.verifyNoMoreInteractions();
        assertThat(captor.getValue().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(captor.getValue().getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(captor.getValue().getCurrentAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(captor.getValue().getPage()).isEqualTo(1);
        assertThat(response.getEventDtoPage().getContent()).containsExactly(eventDto);
    }

    @Test
    void should_not_retrieve_project_notifications_when_account_has_no_project_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> notificationEventListingManager.retrieveProjectNotifications(WORKSPACE_ID, PROJECT_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notificationEventListingService, notificationEventOperationService);
    }

    @Test
    void should_retrieve_unread_count_after_workspace_access_check() {
        when(notificationEventListingService.retrieveUnreadNotificationEventCount(WORKSPACE_ID, ACCOUNT_ID)).thenReturn(7L);

        RetrieveUnreadNotificationEventCountResponse response = notificationEventListingManager.retrieveUnreadNotificationCount(WORKSPACE_ID);

        assertThat(response.getUnreadNotificationCount()).isEqualTo(7L);
        InOrder inOrder = inOrder(workspaceValidator, notificationEventListingService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notificationEventListingService).retrieveUnreadNotificationEventCount(WORKSPACE_ID, ACCOUNT_ID);
        verify(notificationEventOperationService, never()).updateAllAsRead(any(), any());
    }

    @Test
    void should_not_retrieve_unread_count_when_account_is_not_in_workspace() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notificationEventListingManager.retrieveUnreadNotificationCount(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notificationEventListingService);
    }
}
