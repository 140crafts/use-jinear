package co.jinear.core.service.session;

import co.jinear.core.repository.SessionInfoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionInfoUpdateService {

    private final SessionInfoRepository sessionInfoRepository;

    @Transactional
    public void updateOauthConnection(String sessionInfoId, String oauthConnectionId, String clientName) {
        log.info("Update oauth connection of session has started. sessionInfoId: {}, oauthConnectionId: {}", sessionInfoId, oauthConnectionId);
        sessionInfoRepository.updateOauthConnection(sessionInfoId, oauthConnectionId, clientName);
    }
}
