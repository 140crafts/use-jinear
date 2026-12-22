package co.jinear.core.repository.cache.session;

import co.jinear.core.model.vo.auth.SessionStateVo;
import com.google.gson.Gson;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(value = "mock.redis.enabled", havingValue = "false", matchIfMissing = true)
public class RedisSessionStateCacheRepository implements SessionStateCacheRepository {

    private static final String KEY_PREFIX = "session:state:";
    private static final Duration ACTIVE_STATE_TTL = Duration.ofMinutes(10);
    // Keep this longer than ACTIVE_STATE_TTL, so a slow request cannot put a just ended session back as active.
    private static final Duration ENDED_STATE_TTL = Duration.ofMinutes(20);

    private final RedisTemplate<String, String> redisTemplate;
    private final Gson gson;

    @Override
    public Optional<SessionStateVo> retrieve(String sessionInfoId) {
        String key = generateKey(sessionInfoId);
        return Optional.ofNullable(redisTemplate.opsForValue().get(key))
                .map(json -> gson.fromJson(json, SessionStateVo.class));
    }

    @Override
    public void storeActiveIfAbsent(SessionStateVo sessionStateVo) {
        String key = generateKey(sessionStateVo.getSessionInfoId());
        String json = gson.toJson(sessionStateVo);
        redisTemplate.opsForValue().setIfAbsent(key, json, ACTIVE_STATE_TTL);
    }

    @Override
    public void storeEnded(SessionStateVo sessionStateVo) {
        String key = generateKey(sessionStateVo.getSessionInfoId());
        String json = gson.toJson(sessionStateVo);
        redisTemplate.opsForValue().set(key, json, ENDED_STATE_TTL);
    }

    @Override
    public void removeAll(List<String> sessionInfoIds) {
        List<String> keys = sessionInfoIds.stream()
                .map(this::generateKey)
                .toList();
        redisTemplate.delete(keys);
    }

    private String generateKey(String sessionInfoId) {
        return KEY_PREFIX + sessionInfoId;
    }
}
