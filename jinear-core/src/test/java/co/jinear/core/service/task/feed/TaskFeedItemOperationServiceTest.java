package co.jinear.core.service.task.feed;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.InitializeTaskFeedItemVoToEntityConverter;
import co.jinear.core.model.entity.task.TaskFeedItem;
import co.jinear.core.model.vo.task.InitializeTaskFeedItemVo;
import co.jinear.core.repository.task.TaskFeedItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskFeedItemOperationServiceTest extends BaseTest {

    private static final String FEED_ID = "feed-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private TaskFeedItemRepository taskFeedItemRepository;
    @Mock
    private InitializeTaskFeedItemVoToEntityConverter initializeTaskFeedItemVoToEntityConverter;

    private TaskFeedItemOperationService taskFeedItemOperationService;

    @BeforeEach
    void setUp() {
        taskFeedItemOperationService = new TaskFeedItemOperationService(
                taskFeedItemRepository,
                initializeTaskFeedItemVoToEntityConverter
        );
    }

    @Test
    void should_save_converted_task_feed_item() {
        InitializeTaskFeedItemVo initializeTaskFeedItemVo = new InitializeTaskFeedItemVo();
        TaskFeedItem taskFeedItem = new TaskFeedItem();
        when(initializeTaskFeedItemVoToEntityConverter.convert(initializeTaskFeedItemVo)).thenReturn(taskFeedItem);

        taskFeedItemOperationService.initializeTaskFeedItemRelation(initializeTaskFeedItemVo);

        verify(taskFeedItemRepository).save(taskFeedItem);
    }

    @Test
    void should_passivize_all_task_feed_items_of_feed() {
        taskFeedItemOperationService.updateTaskFeedItemsAsPassive(FEED_ID, PASSIVE_ID);

        verify(taskFeedItemRepository).updateTaskFeedItemsAsPassive(FEED_ID, PASSIVE_ID);
    }
}
