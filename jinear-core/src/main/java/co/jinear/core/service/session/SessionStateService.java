package co.jinear.core.service.session;

import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.vo.auth.SessionStateVo;
import co.jinear.core.repository.SessionInfoRepository;
import co.jinear.core.repository.cache.session.SessionStateCacheRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.account.AccountRoleService;
import co.jinear.core.system.util.DateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionStateService {

    private static final int LAST_ACTIVE_STALE_MINUTES = 5;

    private final SessionInfoRepository sessionInfoRepository;
    private final SessionStateCacheRepository sessionStateCacheRepository;
    private final SessionInfoUpdateService sessionInfoUpdateService;
    private final AccountRetrieveService accountRetrieveService;
    private final AccountRoleService accountRoleService;

    public Optional<SessionStateVo> retrieveActiveSessionState(String sessionInfoId, String accountId) {
        return retrieveFromCache(sessionInfoId)
                .or(() -> retrieveFromDatabaseAndCache(sessionInfoId))
                .filter(this::isActive)
                .filter(sessionStateVo -> sessionStateVo.getAccountId().equals(accountId));
    }

    public void markSessionStatesAsEnded(List<String> sessionInfoIds) {
        try {
            sessionInfoIds.stream()
                    .map(this::mapEndedState)
                    .forEach(sessionStateCacheRepository::storeEnded);
        } catch (DataAccessException exception) {
            log.error("Ended sessions could not be written to the cache. They stop when their cached state expires. sessionInfoIds: {}", sessionInfoIds, exception);
        }
    }

    public void evictSessionStatesOfAccount(String accountId) {
        List<String> sessionInfoIds = sessionInfoRepository.findAllByAccountIdAndEndedAtIsNull(accountId).stream()
                .map(SessionInfo::getSessionInfoId)
                .toList();
        log.info("Evict session states has started. accountId: {}, sessionCount: {}", accountId, sessionInfoIds.size());
        if (sessionInfoIds.isEmpty()) {
            return;
        }
        try {
            sessionStateCacheRepository.removeAll(sessionInfoIds);
        } catch (DataAccessException exception) {
            log.error("Session states could not be evicted from the cache. accountId: {}", accountId, exception);
        }
    }

    private Optional<SessionStateVo> retrieveFromCache(String sessionInfoId) {
        try {
            return sessionStateCacheRepository.retrieve(sessionInfoId);
        } catch (DataAccessException exception) {
            log.error("Session state could not be read from the cache, reading the database. sessionInfoId: {}", sessionInfoId, exception);
            return Optional.empty();
        }
    }

    private Optional<SessionStateVo> retrieveFromDatabaseAndCache(String sessionInfoId) {
        Optional<SessionInfo> activeSessionInfo = sessionInfoRepository.findById(sessionInfoId)
                .filter(sessionInfo -> Objects.isNull(sessionInfo.getEndedAt()))
                .filter(sessionInfo -> accountRetrieveService.isAccountActive(sessionInfo.getAccountId()));
        activeSessionInfo.ifPresent(this::updateLastActiveIfStale);
        Optional<SessionStateVo> sessionStateVo = activeSessionInfo.map(this::mapActiveState);
        sessionStateVo.ifPresent(this::storeActiveState);
        return sessionStateVo;
    }

    private void updateLastActiveIfStale(SessionInfo sessionInfo) {
        Date staleBefore = DateHelper.substractMinutes(DateHelper.now(), LAST_ACTIVE_STALE_MINUTES);
        Date lastActiveAt = sessionInfo.getLastActiveAt();
        if (Objects.isNull(lastActiveAt) || lastActiveAt.before(staleBefore)) {
            sessionInfoUpdateService.updateLastActive(sessionInfo.getSessionInfoId());
        }
    }

    private void storeActiveState(SessionStateVo sessionStateVo) {
        try {
            sessionStateCacheRepository.storeActiveIfAbsent(sessionStateVo);
        } catch (DataAccessException exception) {
            log.error("Session state could not be written to the cache. sessionInfoId: {}", sessionStateVo.getSessionInfoId(), exception);
        }
    }

    private boolean isActive(SessionStateVo sessionStateVo) {
        Long expiresAtMillis = sessionStateVo.getExpiresAtMillis();
        boolean expired = Objects.nonNull(expiresAtMillis) && expiresAtMillis <= System.currentTimeMillis();
        return !sessionStateVo.isEnded() && !expired;
    }

    private SessionStateVo mapActiveState(SessionInfo sessionInfo) {
        List<String> authorities = accountRoleService.retrieveAccountAuthorities(sessionInfo.getAccountId()).stream()
                .map(GrantedAuthority::getAuthority)
                .distinct()
                .toList();
        Long expiresAtMillis = Optional.ofNullable(sessionInfo.getExpiresAt())
                .map(Date::getTime)
                .orElse(null);
        SessionStateVo sessionStateVo = new SessionStateVo();
        sessionStateVo.setSessionInfoId(sessionInfo.getSessionInfoId());
        sessionStateVo.setAccountId(sessionInfo.getAccountId());
        sessionStateVo.setExpiresAtMillis(expiresAtMillis);
        sessionStateVo.setAuthorities(authorities);
        return sessionStateVo;
    }

    private SessionStateVo mapEndedState(String sessionInfoId) {
        SessionStateVo sessionStateVo = new SessionStateVo();
        sessionStateVo.setSessionInfoId(sessionInfoId);
        sessionStateVo.setEnded(true);
        return sessionStateVo;
    }
}
