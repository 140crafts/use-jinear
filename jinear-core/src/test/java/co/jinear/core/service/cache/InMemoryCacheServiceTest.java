package co.jinear.core.service.cache;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryCacheServiceTest extends BaseTest {

    private InMemoryCacheService inMemoryCacheService;

    @BeforeEach
    void setUp() {
        inMemoryCacheService = new InMemoryCacheService();
    }

    @Test
    void should_return_a_stored_item_before_it_expires() {
        inMemoryCacheService.put("key", "value", 60);

        assertThat(inMemoryCacheService.hasKey("key")).isTrue();
        assertThat(inMemoryCacheService.get("key")).isEqualTo("value");
    }

    @Test
    void should_not_have_a_key_that_was_never_stored() {
        assertThat(inMemoryCacheService.hasKey("missing")).isFalse();
        assertThat(inMemoryCacheService.get("missing")).isNull();
    }

    @Test
    void should_not_return_an_item_after_it_expires() {
        inMemoryCacheService.put("key", "value", -1);

        assertThat(inMemoryCacheService.hasKey("key")).isFalse();
        assertThat(inMemoryCacheService.get("key")).isNull();
    }

    @Test
    void should_replace_the_item_when_the_same_key_is_stored_again() {
        inMemoryCacheService.put("key", "first", 60);
        inMemoryCacheService.put("key", "second", 60);

        assertThat(inMemoryCacheService.get("key")).isEqualTo("second");
    }

    @Test
    void should_purge_expired_items_when_a_new_item_is_stored() {
        inMemoryCacheService.put("old", "value", -1);
        inMemoryCacheService.put("fresh", "value", 60);

        assertThat(inMemoryCacheService.hasKey("old")).isFalse();
        assertThat(inMemoryCacheService.get("fresh")).isEqualTo("value");
    }

    @Test
    void should_remove_all_items_whose_key_contains_the_given_part() {
        inMemoryCacheService.put("calendar:account-1:a", "one", 60);
        inMemoryCacheService.put("calendar:account-1:b", "two", 60);
        inMemoryCacheService.put("calendar:account-2:a", "three", 60);

        inMemoryCacheService.removeIfKeyContains("account-1");

        assertThat(inMemoryCacheService.get("calendar:account-1:a")).isNull();
        assertThat(inMemoryCacheService.get("calendar:account-1:b")).isNull();
        assertThat(inMemoryCacheService.get("calendar:account-2:a")).isEqualTo("three");
    }

    @Test
    void should_remove_nothing_when_no_key_contains_the_given_part() {
        inMemoryCacheService.put("key", "value", 60);

        inMemoryCacheService.removeIfKeyContains("other");

        assertThat(inMemoryCacheService.get("key")).isEqualTo("value");
    }
}
