package co.jinear.core.service.notification;

import co.jinear.core.converter.notification.InitializeNotificationTargetVoConverter;
import co.jinear.core.converter.notification.NotificationTargetDtoConverter;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.entity.notification.NotificationTarget;
import co.jinear.core.model.vo.notification.NotificationTargetInitializeVo;
import co.jinear.core.repository.NotificationTargetRepository;
import co.jinear.core.service.account.AccountCommunicationPermissionService;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationTargetOperationService {

    private final NotificationTargetRepository notificationTargetRepository;
    private final InitializeNotificationTargetVoConverter initializeNotificationTargetVoConverter;
    private final NotificationTargetDtoConverter notificationTargetDtoConverter;
    private final NotificationTargetRetrieveService notificationTargetRetrieveService;
    private final AccountCommunicationPermissionService accountCommunicationPermissionService;
    private final PassiveService passiveService;

    @Transactional
    public NotificationTargetDto initializeNotificationTarget(NotificationTargetInitializeVo notificationTargetInitializeVo) {
        log.info("Initialize notification target has started. notificationTargetInitializeVo: {}", notificationTargetInitializeVo);
        return notificationTargetRetrieveService.retrieveEntityBySessionIdAndExternalTargetId(notificationTargetInitializeVo.getSessionInfoId(), notificationTargetInitializeVo.getExternalTargetId())
                .map(this::logAndMapExistingTarget)
                .orElseGet(() -> initialize(notificationTargetInitializeVo));
    }

    private NotificationTargetDto logAndMapExistingTarget(NotificationTarget existing) {
        log.info("Notification target already exists related with current session.");
        return notificationTargetDtoConverter.convert(existing);
    }

    private NotificationTargetDto initialize(NotificationTargetInitializeVo notificationTargetInitializeVo) {
        NotificationTarget notificationTarget = initializeNotificationTargetVoConverter.convert(notificationTargetInitializeVo);
        NotificationTarget saved = notificationTargetRepository.save(notificationTarget);
        updateNotificationPermissionsAsGiven(notificationTarget);
        log.info("Initialize notification target has completed. notificationTargetId: {}", saved.getNotificationTargetId());
        return notificationTargetDtoConverter.convert(notificationTarget);
    }

    @Transactional
    public void removeNotificationTargetsOfSessions(String accountId, List<String> sessionInfoIds) {
        log.info("Remove notification targets of sessions has started. accountId: {}, sessionInfoIds: {}", accountId, sessionInfoIds);
        if (notificationTargetRepository.existsByAccountIdAndSessionInfoIdInAndPassiveIdIsNull(accountId, sessionInfoIds)) {
            String passiveId = passiveService.createUserActionPassive(accountId);
            notificationTargetRepository.updateAllBySessionInfoIds(accountId, sessionInfoIds, passiveId);
        }
    }

    @Transactional
    public void updateAllAsPassiveWithAccountId(String accountId, String passiveId) {
        notificationTargetRepository.updateAllByAccountId(accountId, passiveId);
    }

    private void updateNotificationPermissionsAsGiven(NotificationTarget notificationTarget) {
        accountCommunicationPermissionService.updatePushNotification(notificationTarget.getAccountId(), Boolean.TRUE);
    }
}
