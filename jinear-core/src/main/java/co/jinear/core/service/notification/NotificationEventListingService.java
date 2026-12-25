package co.jinear.core.service.notification;

import co.jinear.core.converter.notification.NotificationEventDtoConverter;
import co.jinear.core.model.dto.notification.NotificationEventDto;
import co.jinear.core.model.vo.notification.NotificationEventListingVo;
import co.jinear.core.model.vo.notification.ProjectNotificationEventListingVo;
import co.jinear.core.repository.NotificationEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

import static co.jinear.core.model.enumtype.notification.NotificationType.MESSAGING_NEW_MESSAGE_CONVERSATION;
import static co.jinear.core.model.enumtype.notification.NotificationType.MESSAGING_NEW_MESSAGE_THREAD;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationEventListingService {

    private static final int PAGE_SIZE = 150;

    private final NotificationEventRepository notificationEventRepository;
    private final NotificationEventDtoConverter notificationEventDtoConverter;

    public Page<NotificationEventDto> retrieveNotificationEvents(NotificationEventListingVo notificationEventListingVo) {
        log.info("Retrieve notification events has started. notificationEventListingVo: {}", notificationEventListingVo);
        return notificationEventRepository
                .findAllByWorkspaceIdAndAccountIdAndNotificationTypeIsNotInAndPassiveIdIsNullOrderByCreatedDateDesc(
                        notificationEventListingVo.getWorkspaceId(),
                        notificationEventListingVo.getCurrentAccountId(),
                        List.of(MESSAGING_NEW_MESSAGE_THREAD, MESSAGING_NEW_MESSAGE_CONVERSATION),
                        PageRequest.of(notificationEventListingVo.getPage(), PAGE_SIZE))
                .map(notificationEventDtoConverter::convert);
    }

    public Page<NotificationEventDto> retrieveProjectNotificationEvents(ProjectNotificationEventListingVo projectNotificationEventListingVo) {
        log.info("Retrieve project notification events has started. projectNotificationEventListingVo: {}", projectNotificationEventListingVo);
        return notificationEventRepository
                .findAllByWorkspaceIdAndProjectIdAndAccountIdAndNotificationTypeIsNotInAndPassiveIdIsNullOrderByCreatedDateDesc(
                        projectNotificationEventListingVo.getWorkspaceId(),
                        projectNotificationEventListingVo.getProjectId(),
                        projectNotificationEventListingVo.getCurrentAccountId(),
                        List.of(MESSAGING_NEW_MESSAGE_THREAD, MESSAGING_NEW_MESSAGE_CONVERSATION),
                        PageRequest.of(projectNotificationEventListingVo.getPage(), PAGE_SIZE))
                .map(notificationEventDtoConverter::convert);
    }

    public Long retrieveUnreadNotificationEventCount(String workspaceId, String currentAccountId) {
        log.info("Retrieve notification events has started. workspaceId: {}, currentAccountId: {}", workspaceId, currentAccountId);
        return notificationEventRepository.countAllByWorkspaceIdAndAccountIdAndIsReadAndPassiveIdIsNull(workspaceId, currentAccountId, Boolean.FALSE);
    }
}
