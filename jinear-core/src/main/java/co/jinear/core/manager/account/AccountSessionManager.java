package co.jinear.core.manager.account;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.session.AccountSessionDto;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.auth.AccountSessionListingResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.session.SessionEndService;
import co.jinear.core.service.session.SessionListingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountSessionManager {

    private final SessionInfoService sessionInfoService;
    private final SessionListingService sessionListingService;
    private final SessionEndService sessionEndService;

    public AccountSessionListingResponse retrieveSessions() {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentSessionInfoId = sessionInfoService.currentAccountSessionId();
        log.info("Retrieve account sessions has started. accountId: {}", currentAccountId);
        List<AccountSessionDto> accountSessionDtoList = sessionListingService.retrieveActiveBrowserSessions(currentAccountId, currentSessionInfoId);
        return mapResponse(accountSessionDtoList);
    }

    public BaseResponse endSession(String sessionInfoId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentSessionInfoId = sessionInfoService.currentAccountSessionId();
        log.info("End account session has started. accountId: {}, sessionInfoId: {}", currentAccountId, sessionInfoId);
        validateNotCurrentSession(sessionInfoId, currentSessionInfoId);
        sessionEndService.endActiveBrowserSession(currentAccountId, sessionInfoId, SessionEndReason.ENDED_BY_USER);
        return new BaseResponse();
    }

    public BaseResponse endOtherSessions() {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentSessionInfoId = sessionInfoService.currentAccountSessionId();
        log.info("End other account sessions has started. accountId: {}", currentAccountId);
        sessionEndService.endOtherBrowserSessions(currentAccountId, currentSessionInfoId, SessionEndReason.ENDED_BY_USER);
        return new BaseResponse();
    }

    private void validateNotCurrentSession(String sessionInfoId, String currentSessionInfoId) {
        if (sessionInfoId.equals(currentSessionInfoId)) {
            throw new BusinessException("account.current-session-cannot-be-ended");
        }
    }

    private AccountSessionListingResponse mapResponse(List<AccountSessionDto> accountSessionDtoList) {
        AccountSessionListingResponse accountSessionListingResponse = new AccountSessionListingResponse();
        accountSessionListingResponse.setAccountSessionDtoList(accountSessionDtoList);
        return accountSessionListingResponse;
    }
}
