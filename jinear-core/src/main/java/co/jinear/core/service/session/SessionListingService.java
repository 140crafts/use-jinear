package co.jinear.core.service.session;

import co.jinear.core.converter.auth.AccountSessionDtoConverter;
import co.jinear.core.model.dto.session.AccountSessionDto;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.repository.SessionInfoRepository;
import co.jinear.core.system.JwtHelper;
import co.jinear.core.system.util.DateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionListingService {

    private final SessionInfoRepository sessionInfoRepository;
    private final AccountSessionDtoConverter accountSessionDtoConverter;

    public List<AccountSessionDto> retrieveActiveBrowserSessions(String accountId, String currentSessionInfoId) {
        log.info("Retrieve active browser sessions has started. accountId: {}", accountId);
        return retrieveActiveBrowserSessionEntities(accountId).stream()
                .map(sessionInfo -> accountSessionDtoConverter.convert(sessionInfo, currentSessionInfoId))
                .toList();
    }

    public List<String> retrieveActiveBrowserSessionIds(String accountId) {
        return retrieveActiveBrowserSessionEntities(accountId).stream()
                .map(SessionInfo::getSessionInfoId)
                .toList();
    }

    private List<SessionInfo> retrieveActiveBrowserSessionEntities(String accountId) {
        Date now = DateHelper.now();
        Date oldestCreatedDate = DateHelper.addDays(now, -JwtHelper.JWT_TOKEN_VALIDITY);
        return sessionInfoRepository.findAllActiveSessionsWithoutProvider(accountId, ProviderType.OAUTH_CONNECTION, now, oldestCreatedDate);
    }
}
