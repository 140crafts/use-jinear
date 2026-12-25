package co.jinear.core.service.session;

import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Predicate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionEndService {

    private final SessionListingService sessionListingService;
    private final SessionInfoUpdateService sessionInfoUpdateService;
    private final SessionStateService sessionStateService;

    public void endSession(String accountId, String sessionInfoId, SessionEndReason endReason) {
        endSessions(accountId, List.of(sessionInfoId), endReason);
    }

    public void endActiveBrowserSession(String accountId, String sessionInfoId, SessionEndReason endReason) {
        List<String> sessionInfoIds = sessionListingService.retrieveActiveBrowserSessionIds(accountId).stream()
                .filter(sessionInfoId::equals)
                .toList();
        if (sessionInfoIds.isEmpty()) {
            throw new NotFoundException();
        }
        endSessions(accountId, sessionInfoIds, endReason);
    }

    public void endOtherBrowserSessions(String accountId, String currentSessionInfoId, SessionEndReason endReason) {
        List<String> sessionInfoIds = sessionListingService.retrieveActiveBrowserSessionIds(accountId).stream()
                .filter(Predicate.not(sessionInfoId -> sessionInfoId.equals(currentSessionInfoId)))
                .toList();
        endSessions(accountId, sessionInfoIds, endReason);
    }

    public void endAllBrowserSessions(String accountId, SessionEndReason endReason) {
        List<String> sessionInfoIds = sessionListingService.retrieveActiveBrowserSessionIds(accountId);
        endSessions(accountId, sessionInfoIds, endReason);
    }

    // The cache is written after the transaction of the update is committed.
    private void endSessions(String accountId, List<String> sessionInfoIds, SessionEndReason endReason) {
        log.info("End sessions has started. accountId: {}, sessionCount: {}, endReason: {}", accountId, sessionInfoIds.size(), endReason);
        if (sessionInfoIds.isEmpty()) {
            return;
        }
        sessionInfoUpdateService.endSessions(accountId, sessionInfoIds, endReason);
        sessionStateService.markSessionStatesAsEnded(sessionInfoIds);
    }
}
