package co.jinear.core.service.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notification.NotificationEventDtoConverter;
import co.jinear.core.model.dto.notification.NotificationEventDto;
import co.jinear.core.model.entity.notification.NotificationEvent;
import co.jinear.core.model.enumtype.notification.NotificationType;
import co.jinear.core.model.vo.notification.NotificationEventListingVo;
import co.jinear.core.model.vo.notification.ProjectNotificationEventListingVo;
import co.jinear.core.repository.NotificationEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class NotificationEventListingServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final List<NotificationType> EXCLUDED_TYPES = List.of(NotificationType.MESSAGING_NEW_MESSAGE_THREAD, NotificationType.MESSAGING_NEW_MESSAGE_CONVERSATION);

    @Mock
    private NotificationEventRepository notificationEventRepository;
    @Mock
    private NotificationEventDtoConverter notificationEventDtoConverter;

    private NotificationEventListingService notificationEventListingService;

    @BeforeEach
    void setUp() {
        notificationEventListingService = new NotificationEventListingService(notificationEventRepository, notificationEventDtoConverter);
    }

    @Test
    void should_retrieve_workspace_notifications_without_messaging_types_in_pages_of_150() {
        NotificationEventListingVo listingVo = new NotificationEventListingVo();
        listingVo.setWorkspaceId(WORKSPACE_ID);
        listingVo.setCurrentAccountId(ACCOUNT_ID);
        listingVo.setPage(3);
        NotificationEvent notificationEvent = new NotificationEvent();
        NotificationEventDto eventDto = new NotificationEventDto();
        Page<NotificationEvent> eventPage = new PageImpl<>(List.of(notificationEvent));
        when(notificationEventRepository.findAllByWorkspaceIdAndAccountIdAndNotificationTypeIsNotInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, ACCOUNT_ID, EXCLUDED_TYPES, PageRequest.of(3, 150))).thenReturn(eventPage);
        when(notificationEventDtoConverter.convert(notificationEvent)).thenReturn(eventDto);

        Page<NotificationEventDto> result = notificationEventListingService.retrieveNotificationEvents(listingVo);

        assertThat(result.getContent()).containsExactly(eventDto);
    }

    @Test
    void should_retrieve_project_notifications_without_messaging_types_in_pages_of_150() {
        ProjectNotificationEventListingVo listingVo = new ProjectNotificationEventListingVo();
        listingVo.setWorkspaceId(WORKSPACE_ID);
        listingVo.setProjectId(PROJECT_ID);
        listingVo.setCurrentAccountId(ACCOUNT_ID);
        listingVo.setPage(0);
        NotificationEvent notificationEvent = new NotificationEvent();
        NotificationEventDto eventDto = new NotificationEventDto();
        Page<NotificationEvent> eventPage = new PageImpl<>(List.of(notificationEvent));
        when(notificationEventRepository.findAllByWorkspaceIdAndProjectIdAndAccountIdAndNotificationTypeIsNotInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID, EXCLUDED_TYPES, PageRequest.of(0, 150))).thenReturn(eventPage);
        when(notificationEventDtoConverter.convert(notificationEvent)).thenReturn(eventDto);

        Page<NotificationEventDto> result = notificationEventListingService.retrieveProjectNotificationEvents(listingVo);

        assertThat(result.getContent()).containsExactly(eventDto);
    }

    @Test
    void should_count_unread_active_notifications_of_the_account_in_the_workspace() {
        when(notificationEventRepository.countAllByWorkspaceIdAndAccountIdAndIsReadAndPassiveIdIsNull(WORKSPACE_ID, ACCOUNT_ID, Boolean.FALSE)).thenReturn(4L);

        Long result = notificationEventListingService.retrieveUnreadNotificationEventCount(WORKSPACE_ID, ACCOUNT_ID);

        assertThat(result).isEqualTo(4L);
    }
}
