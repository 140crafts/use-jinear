package co.jinear.core.service.session;

import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.model.vo.auth.RequestClientVo;
import co.jinear.core.repository.SessionInfoRepository;
import co.jinear.core.service.notification.NotificationTargetOperationService;
import co.jinear.core.system.util.DateHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionInfoUpdateService {

    private final SessionInfoRepository sessionInfoRepository;
    private final RequestClientRetrieveService requestClientRetrieveService;
    private final NotificationTargetOperationService notificationTargetOperationService;

    @Transactional
    public void updateOauthConnection(String sessionInfoId, String oauthConnectionId, String clientName) {
        log.info("Update oauth connection of session has started. sessionInfoId: {}, oauthConnectionId: {}", sessionInfoId, oauthConnectionId);
        sessionInfoRepository.updateOauthConnection(sessionInfoId, oauthConnectionId, clientName);
    }

    @Transactional
    public void updateLastActive(String sessionInfoId) {
        RequestClientVo requestClientVo = requestClientRetrieveService.retrieveClientOfCurrentRequest();
        sessionInfoRepository.updateLastActiveOfNotEndedSession(sessionInfoId, DateHelper.now(), requestClientVo.getRemoteAddr(), requestClientVo.getUserAgent());
    }

    @Transactional
    public void endSessions(String accountId, List<String> sessionInfoIds, SessionEndReason endReason) {
        log.info("End sessions in database has started. accountId: {}, sessionInfoIds: {}, endReason: {}", accountId, sessionInfoIds, endReason);
        sessionInfoRepository.updateAsEnded(accountId, sessionInfoIds, DateHelper.now(), endReason);
        notificationTargetOperationService.removeNotificationTargetsOfSessions(accountId, sessionInfoIds);
    }
}
