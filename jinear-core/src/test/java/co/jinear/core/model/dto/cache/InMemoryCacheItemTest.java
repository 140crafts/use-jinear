package co.jinear.core.model.dto.cache;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryCacheItemTest extends BaseTest {

    @Test
    void should_not_expire_when_there_is_no_expiry_time() {
        InMemoryCacheItem item = new InMemoryCacheItem("value", null);

        assertThat(item.isExpired()).isFalse();
        assertThat(item.isNotExpired()).isTrue();
    }

    @Test
    void should_not_be_expired_before_the_expiry_time() {
        InMemoryCacheItem item = new InMemoryCacheItem("value", LocalDateTime.now().plusMinutes(1));

        assertThat(item.isExpired()).isFalse();
        assertThat(item.isNotExpired()).isTrue();
    }

    @Test
    void should_be_expired_after_the_expiry_time() {
        InMemoryCacheItem item = new InMemoryCacheItem("value", LocalDateTime.now().minusSeconds(1));

        assertThat(item.isExpired()).isTrue();
        assertThat(item.isNotExpired()).isFalse();
    }
}
