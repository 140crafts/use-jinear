package co.jinear.core.service.task.feed;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskFeedItemToDtoConverter;
import co.jinear.core.model.dto.task.TaskFeedItemDto;
import co.jinear.core.model.entity.task.TaskFeedItem;
import co.jinear.core.repository.task.TaskFeedItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskFeedItemRetrieveServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";
    private static final String FEED_ID = "feed-1";

    @Mock
    private TaskFeedItemRepository taskFeedItemRepository;
    @Mock
    private TaskFeedItemToDtoConverter taskFeedItemToDtoConverter;

    private TaskFeedItemRetrieveService taskFeedItemRetrieveService;

    @BeforeEach
    void setUp() {
        taskFeedItemRetrieveService = new TaskFeedItemRetrieveService(
                taskFeedItemRepository,
                taskFeedItemToDtoConverter
        );
    }

    @Test
    void should_retrieve_active_task_feed_items_of_given_feeds() {
        TaskFeedItem taskFeedItem = new TaskFeedItem();
        TaskFeedItemDto taskFeedItemDto = new TaskFeedItemDto();
        when(taskFeedItemRepository.findAllByTaskIdAndFeedIdIsInAndPassiveIdIsNull(TASK_ID, List.of(FEED_ID))).thenReturn(List.of(taskFeedItem));
        when(taskFeedItemToDtoConverter.convert(taskFeedItem)).thenReturn(taskFeedItemDto);

        List<TaskFeedItemDto> taskFeedItems = taskFeedItemRetrieveService.retrieveTaskFeedItems(TASK_ID, List.of(FEED_ID));

        assertThat(taskFeedItems).containsExactly(taskFeedItemDto);
    }

    @Test
    void should_count_active_task_feed_items() {
        when(taskFeedItemRepository.countAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(4L);

        Long taskFeedItemCount = taskFeedItemRetrieveService.retrieveTaskFeedItemCount(TASK_ID);

        assertThat(taskFeedItemCount).isEqualTo(4L);
    }
}
