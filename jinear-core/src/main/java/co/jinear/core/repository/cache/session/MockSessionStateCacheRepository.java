package co.jinear.core.repository.cache.session;

import co.jinear.core.model.vo.auth.SessionStateVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Slf4j
@Repository
@ConditionalOnProperty(value = "mock.redis.enabled", havingValue = "true")
public class MockSessionStateCacheRepository implements SessionStateCacheRepository {

    @Override
    public Optional<SessionStateVo> retrieve(String sessionInfoId) {
        return Optional.empty();
    }

    @Override
    public void storeActiveIfAbsent(SessionStateVo sessionStateVo) {
        log.info("[Mock] Store active session state. sessionInfoId: {}", sessionStateVo.getSessionInfoId());
    }

    @Override
    public void storeEnded(SessionStateVo sessionStateVo) {
        log.info("[Mock] Store ended session state. sessionInfoId: {}", sessionStateVo.getSessionInfoId());
    }

    @Override
    public void removeAll(List<String> sessionInfoIds) {
        log.info("[Mock] Remove session states. sessionInfoIds: {}", sessionInfoIds);
    }
}
