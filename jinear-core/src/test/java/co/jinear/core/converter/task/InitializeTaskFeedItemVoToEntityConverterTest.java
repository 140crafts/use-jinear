package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.task.TaskFeedItem;
import co.jinear.core.model.vo.task.InitializeTaskFeedItemVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeTaskFeedItemVoToEntityConverterTest extends BaseTest {

    private InitializeTaskFeedItemVoToEntityConverter initializeTaskFeedItemVoToEntityConverter;

    @BeforeEach
    void setUp() {
        initializeTaskFeedItemVoToEntityConverter = Mappers.getMapper(InitializeTaskFeedItemVoToEntityConverter.class);
    }

    @Test
    void should_map() {
        InitializeTaskFeedItemVo initializeTaskFeedItemVo = new InitializeTaskFeedItemVo("task-1", "feed-1", "feed-item-1");

        TaskFeedItem taskFeedItem = initializeTaskFeedItemVoToEntityConverter.convert(initializeTaskFeedItemVo);

        assertThat(taskFeedItem.getTaskFeedItemId()).isNull();
        assertThat(taskFeedItem.getTaskId()).isEqualTo("task-1");
        assertThat(taskFeedItem.getFeedId()).isEqualTo("feed-1");
        assertThat(taskFeedItem.getFeedItemId()).isEqualTo("feed-item-1");
    }
}
