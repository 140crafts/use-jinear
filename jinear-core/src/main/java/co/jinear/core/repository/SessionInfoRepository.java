package co.jinear.core.repository;

import co.jinear.core.model.entity.SessionInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SessionInfoRepository extends JpaRepository<SessionInfo, String> {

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
}
