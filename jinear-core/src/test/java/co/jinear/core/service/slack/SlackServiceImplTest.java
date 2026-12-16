package co.jinear.core.service.slack;

import co.jinear.core.configuration.BaseTest;
import com.hubspot.algebra.Result;
import com.hubspot.slack.client.SlackClient;
import com.hubspot.slack.client.methods.params.chat.ChatPostMessageParams;
import com.hubspot.slack.client.models.response.chat.ChatPostMessageResponse;
import com.hubspot.slack.client.models.response.SlackError;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SlackServiceImplTest extends BaseTest {

    @Mock
    private SlackClient slackClient;
    @Mock
    private ChatPostMessageResponse chatPostMessageResponse;

    private SlackServiceImpl slackServiceImpl;

    @BeforeEach
    void setUp() {
        slackServiceImpl = new SlackServiceImpl(slackClient);
    }

    @Test
    void should_post_the_message_to_the_events_channel() {
        Result<ChatPostMessageResponse, SlackError> okResult = Result.ok(chatPostMessageResponse);
        when(slackClient.postMessage(any(ChatPostMessageParams.class))).thenReturn(CompletableFuture.completedFuture(okResult));

        slackServiceImpl.sendEventMessage("hello");

        ArgumentCaptor<ChatPostMessageParams> captor = ArgumentCaptor.forClass(ChatPostMessageParams.class);
        verify(slackClient).postMessage(captor.capture());
        assertThat(captor.getValue().getText()).contains("hello");
        assertThat(captor.getValue().getChannelId()).isEqualTo("jinear-events");
    }

    @Test
    void should_format_the_message_before_posting() {
        Result<ChatPostMessageResponse, SlackError> okResult = Result.ok(chatPostMessageResponse);
        when(slackClient.postMessage(any(ChatPostMessageParams.class))).thenReturn(CompletableFuture.completedFuture(okResult));

        slackServiceImpl.sendEventMessage("hello %s %d", "world", 3);

        ArgumentCaptor<ChatPostMessageParams> captor = ArgumentCaptor.forClass(ChatPostMessageParams.class);
        verify(slackClient).postMessage(captor.capture());
        assertThat(captor.getValue().getText()).contains("hello world 3");
    }

    @Test
    void should_pass_a_failed_call_to_the_caller() {
        CompletableFuture<Result<ChatPostMessageResponse, SlackError>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("slack down"));
        when(slackClient.postMessage(any(ChatPostMessageParams.class))).thenReturn(failed);

        assertThatThrownBy(() -> slackServiceImpl.sendMessage("hello", "channel-1"))
                .isInstanceOf(CompletionException.class);
    }
}
