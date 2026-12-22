package co.jinear.core.repository;

import co.jinear.core.model.entity.SessionInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;

public interface SessionInfoRepository extends JpaRepository<SessionInfo, String> {

    List<SessionInfo> findAllByAccountIdAndEndedAtIsNull(String accountId);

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
