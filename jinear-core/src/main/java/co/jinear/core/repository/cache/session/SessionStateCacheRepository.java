package co.jinear.core.repository.cache.session;

import co.jinear.core.model.vo.auth.SessionStateVo;

import java.util.List;
import java.util.Optional;

public interface SessionStateCacheRepository {

    Optional<SessionStateVo> retrieve(String sessionInfoId);

    void storeActiveIfAbsent(SessionStateVo sessionStateVo);

    void storeEnded(SessionStateVo sessionStateVo);

    void removeAll(List<String> sessionInfoIds);
}
