package co.jinear.core.service.session;

import co.jinear.core.model.vo.auth.RequestClientVo;
import co.jinear.core.repository.SessionInfoRepository;
import co.jinear.core.system.util.DateHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionInfoUpdateService {

    private final SessionInfoRepository sessionInfoRepository;
    private final RequestClientRetrieveService requestClientRetrieveService;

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
}
