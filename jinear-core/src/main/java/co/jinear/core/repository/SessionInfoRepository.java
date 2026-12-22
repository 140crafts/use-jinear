package co.jinear.core.repository;

import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;

public interface SessionInfoRepository extends JpaRepository<SessionInfo, String> {

    List<SessionInfo> findAllByAccountIdAndEndedAtIsNull(String accountId);

    List<SessionInfo> findAllBySessionInfoIdInAndProviderAndClientNameIsNotNull(List<String> sessionInfoIds, ProviderType provider);

    @Query("""
            select sessionInfo from SessionInfo sessionInfo
                where
                    sessionInfo.accountId = :accountId and
                    sessionInfo.endedAt is null and
                    (sessionInfo.provider is null or sessionInfo.provider <> :excludedProvider) and
                    (sessionInfo.expiresAt > :now or (sessionInfo.expiresAt is null and sessionInfo.createdDate > :oldestCreatedDate))
                order by coalesce(sessionInfo.lastActiveAt, sessionInfo.createdDate) desc
                """)
    List<SessionInfo> findAllActiveSessionsWithoutProvider(@Param("accountId") String accountId,
                                                           @Param("excludedProvider") ProviderType excludedProvider,
                                                           @Param("now") Date now,
                                                           @Param("oldestCreatedDate") Date oldestCreatedDate);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update SessionInfo sessionInfo
                set sessionInfo.endedAt = :endedAt,
                    sessionInfo.endReason = :endReason
                    where
                        sessionInfo.accountId = :accountId and
                        sessionInfo.sessionInfoId in :sessionInfoIds and
                        sessionInfo.endedAt is null
                """)
    void updateAsEnded(@Param("accountId") String accountId,
                       @Param("sessionInfoIds") List<String> sessionInfoIds,
                       @Param("endedAt") Date endedAt,
                       @Param("endReason") SessionEndReason endReason);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update SessionInfo sessionInfo
                set sessionInfo.oauthConnectionId = :oauthConnectionId,
                    sessionInfo.clientName = :clientName
                    where
                        sessionInfo.sessionInfoId = :sessionInfoId
                """)
    void updateOauthConnection(@Param("sessionInfoId") String sessionInfoId,
                               @Param("oauthConnectionId") String oauthConnectionId,
                               @Param("clientName") String clientName);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update SessionInfo sessionInfo
                set sessionInfo.lastActiveAt = :lastActiveAt,
                    sessionInfo.remoteAddr = :remoteAddr,
                    sessionInfo.userAgent = :userAgent
                    where
                        sessionInfo.sessionInfoId = :sessionInfoId and
                        sessionInfo.endedAt is null
                """)
    void updateLastActiveOfNotEndedSession(@Param("sessionInfoId") String sessionInfoId,
                                           @Param("lastActiveAt") Date lastActiveAt,
                                           @Param("remoteAddr") String remoteAddr,
                                           @Param("userAgent") String userAgent);
}
