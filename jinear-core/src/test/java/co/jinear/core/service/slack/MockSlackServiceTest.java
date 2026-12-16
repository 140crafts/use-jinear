package co.jinear.core.service.slack;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.MissingFormatArgumentException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MockSlackServiceTest extends BaseTest {

    private final MockSlackService mockSlackService = new MockSlackService();

    @Test
    void should_accept_a_plain_message() {
        assertThatCode(() -> mockSlackService.sendEventMessage("hello")).doesNotThrowAnyException();
    }

    @Test
    void should_accept_a_formatted_message() {
        assertThatCode(() -> mockSlackService.sendEventMessage("hello %s %d", "world", 3)).doesNotThrowAnyException();
    }

    @Test
    void should_refuse_a_format_with_too_few_arguments() {
        assertThatThrownBy(() -> mockSlackService.sendEventMessage("hello %s %s", "world"))
                .isInstanceOf(MissingFormatArgumentException.class);
    }
}
