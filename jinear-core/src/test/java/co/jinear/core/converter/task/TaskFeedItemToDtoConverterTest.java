package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.feed.FeedDtoConverter;
import co.jinear.core.model.dto.feed.FeedDto;
import co.jinear.core.model.dto.task.TaskFeedItemDto;
import co.jinear.core.model.entity.feed.Feed;
import co.jinear.core.model.entity.task.TaskFeedItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskFeedItemToDtoConverterTest extends BaseTest {

    private static final Date CREATED_DATE = new Date(1_765_000_000_000L);

    @Mock
    private FeedDtoConverter feedDtoConverter;

    private TaskFeedItemToDtoConverter taskFeedItemToDtoConverter;

    @BeforeEach
    void setUp() {
        taskFeedItemToDtoConverter = new TaskFeedItemToDtoConverterImpl(feedDtoConverter);
    }

    @Test
    void should_map() {
        Feed feed = new Feed();
        FeedDto feedDto = new FeedDto();
        TaskFeedItem taskFeedItem = new TaskFeedItem();
        taskFeedItem.setTaskFeedItemId("task-feed-item-1");
        taskFeedItem.setTaskId("task-1");
        taskFeedItem.setFeedId("feed-1");
        taskFeedItem.setFeedItemId("feed-item-1");
        taskFeedItem.setFeed(feed);
        taskFeedItem.setCreatedDate(CREATED_DATE);
        when(feedDtoConverter.convert(feed)).thenReturn(feedDto);

        TaskFeedItemDto taskFeedItemDto = taskFeedItemToDtoConverter.convert(taskFeedItem);

        assertThat(taskFeedItemDto.getTaskFeedItemId()).isEqualTo("task-feed-item-1");
        assertThat(taskFeedItemDto.getTaskId()).isEqualTo("task-1");
        assertThat(taskFeedItemDto.getFeedId()).isEqualTo("feed-1");
        assertThat(taskFeedItemDto.getFeedItemId()).isEqualTo("feed-item-1");
        assertThat(taskFeedItemDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(taskFeedItemDto.getFeed()).isSameAs(feedDto);
    }
}
