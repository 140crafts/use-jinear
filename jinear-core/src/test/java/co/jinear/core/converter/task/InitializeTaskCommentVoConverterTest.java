package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.task.InitializeTaskCommentRequest;
import co.jinear.core.model.vo.task.InitializeTaskCommentVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeTaskCommentVoConverterTest extends BaseTest {

    private InitializeTaskCommentVoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(InitializeTaskCommentVoConverter.class);
    }

    @Test
    void should_map() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId("task-1");
        request.setComment("Hello");
        request.setQuoteCommentId("comment-0");

        InitializeTaskCommentVo result = converter.convert(request, "owner-1", "session-1");

        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getOwnerSessionId()).isEqualTo("session-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getComment()).isEqualTo("Hello");
        assertThat(result.getQuoteCommentId()).isEqualTo("comment-0");
    }

    @Test
    void should_map_absent_quote_as_null() {
        InitializeTaskCommentRequest request = new InitializeTaskCommentRequest();
        request.setTaskId("task-1");
        request.setComment("Hello");

        InitializeTaskCommentVo result = converter.convert(request, "owner-1", "session-1");

        assertThat(result.getQuoteCommentId()).isNull();
    }
}
