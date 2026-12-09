package co.jinear.core.service.lock;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RedisKeyGeneratorTest extends BaseTest {

    private final RedisKeyGenerator redisKeyGenerator = new RedisKeyGenerator();

    @Test
    void should_join_source_key_lock_prefix_and_value() {
        String key = redisKeyGenerator.generateLockKey(LockSourceType.TASK_BOARD_EDIT, "board-1");

        assertThat(key).isEqualTo("task-board:edit:lock:board-1");
    }

    @Test
    void should_generate_different_keys_for_different_sources() {
        String first = redisKeyGenerator.generateLockKey(LockSourceType.NOTE_INIT, "id");
        String second = redisKeyGenerator.generateLockKey(LockSourceType.NOTE_UPDATE, "id");

        assertThat(first).isNotEqualTo(second);
    }
}
