package co.jinear.core.repository.cache.session;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.auth.SessionStateVo;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisSessionStateCacheRepositoryTest extends BaseTest {

    private static final String SESSION_INFO_ID = "session-1";
    private static final String KEY = "session:state:session-1";

    @Mock
    private RedisTemplate<String, String> redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private RedisSessionStateCacheRepository redisSessionStateCacheRepository;

    @BeforeEach
    void setUp() {
        redisSessionStateCacheRepository = new RedisSessionStateCacheRepository(redisTemplate, new Gson());
    }

    @Test
    void should_read_back_the_active_state_that_it_stored_for_ten_minutes() {
        SessionStateVo sessionStateVo = buildState();
        sessionStateVo.setAccountId("account-1");
        sessionStateVo.setExpiresAtMillis(1_900_000_000_000L);
        sessionStateVo.setAuthorities(List.of("ROLE_USER"));
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        redisSessionStateCacheRepository.storeActiveIfAbsent(sessionStateVo);

        verify(valueOperations).setIfAbsent(eq(KEY), jsonCaptor.capture(), eq(Duration.ofMinutes(10)));
        when(valueOperations.get(KEY)).thenReturn(jsonCaptor.getValue());
        Optional<SessionStateVo> stored = redisSessionStateCacheRepository.retrieve(SESSION_INFO_ID);
        assertThat(stored).get().usingRecursiveComparison().isEqualTo(sessionStateVo);
    }

    @Test
    void should_overwrite_the_state_of_an_ended_session_for_longer_than_an_active_one() {
        SessionStateVo sessionStateVo = buildState();
        sessionStateVo.setEnded(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        redisSessionStateCacheRepository.storeEnded(sessionStateVo);

        verify(valueOperations).set(eq(KEY), anyString(), eq(Duration.ofMinutes(20)));
    }

    @Test
    void should_return_empty_when_the_state_is_not_cached() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        assertThat(redisSessionStateCacheRepository.retrieve(SESSION_INFO_ID)).isEmpty();
    }

    @Test
    void should_remove_states_by_their_keys() {
        redisSessionStateCacheRepository.removeAll(List.of(SESSION_INFO_ID, "session-2"));

        verify(redisTemplate).delete(List.of(KEY, "session:state:session-2"));
    }

    private SessionStateVo buildState() {
        SessionStateVo sessionStateVo = new SessionStateVo();
        sessionStateVo.setSessionInfoId(SESSION_INFO_ID);
        return sessionStateVo;
    }
}
