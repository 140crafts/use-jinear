package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.feed.FeedDto;
import co.jinear.core.model.dto.feed.FeedMemberDto;
import co.jinear.core.model.dto.integration.FeedContentItemDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskFeedItemDto;
import co.jinear.core.model.dto.task.TaskFeedItemListDto;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import co.jinear.core.model.response.task.TaskFeedItemResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.feed.FeedMemberRetrieveService;
import co.jinear.core.service.integration.feed.IntegrationFeedRetrieveStrategy;
import co.jinear.core.service.integration.feed.IntegrationFeedRetrieveStrategyFactory;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.feed.TaskFeedItemRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskFeedItemManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TASK_ID = "task-1";
    private static final String FEED_ID = "feed-1";
    private static final String FEED_ITEM_ID = "thread-1";

    @Mock
    private TaskFeedItemRetrieveService taskFeedItemRetrieveService;
    @Mock
    private FeedMemberRetrieveService feedMemberRetrieveService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private IntegrationFeedRetrieveStrategyFactory integrationFeedRetrieveStrategyFactory;
    @Mock
    private IntegrationFeedRetrieveStrategy integrationFeedRetrieveStrategy;

    private TaskFeedItemManager taskFeedItemManager;

    @BeforeEach
    void setUp() {
        taskFeedItemManager = new TaskFeedItemManager(
                taskFeedItemRetrieveService,
                feedMemberRetrieveService,
                taskRetrieveService,
                taskAccessValidator,
                sessionInfoService,
                integrationFeedRetrieveStrategyFactory
        );
    }

    @Test
    void should_retrieve_feed_items_of_task_from_feeds_of_account_with_total_count() {
        TaskDto taskDto = buildTaskDto();
        FeedMemberDto feedMemberDto = new FeedMemberDto();
        feedMemberDto.setFeedId(FEED_ID);
        FeedDto feedDto = new FeedDto();
        feedDto.setFeedId(FEED_ID);
        feedDto.setProvider(IntegrationProvider.GOOGLE);
        TaskFeedItemDto taskFeedItemDto = new TaskFeedItemDto();
        taskFeedItemDto.setFeedItemId(FEED_ITEM_ID);
        taskFeedItemDto.setFeed(feedDto);
        FeedContentItemDto feedContentItemDto = new FeedContentItemDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(feedMemberRetrieveService.retrieveAccountFeeds(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(feedMemberDto));
        when(taskFeedItemRetrieveService.retrieveTaskFeedItems(TASK_ID, List.of(FEED_ID))).thenReturn(List.of(taskFeedItemDto));
        when(integrationFeedRetrieveStrategyFactory.getStrategy(IntegrationProvider.GOOGLE)).thenReturn(integrationFeedRetrieveStrategy);
        when(integrationFeedRetrieveStrategy.retrieveFeedItem(feedDto, FEED_ITEM_ID)).thenReturn(feedContentItemDto);
        when(taskFeedItemRetrieveService.retrieveTaskFeedItemCount(TASK_ID)).thenReturn(3L);

        TaskFeedItemResponse response = taskFeedItemManager.retrieveTaskFeedItems(TASK_ID);

        TaskFeedItemListDto taskFeedItemListDto = response.getTaskFeedItemListDto();
        assertThat(taskFeedItemListDto.getFeedContentItemList()).containsExactly(feedContentItemDto);
        assertThat(taskFeedItemListDto.getTotalItemCount()).isEqualTo(3L);
        InOrder inOrder = inOrder(sessionInfoService, taskRetrieveService, taskAccessValidator, feedMemberRetrieveService, taskFeedItemRetrieveService,
                integrationFeedRetrieveStrategyFactory, integrationFeedRetrieveStrategy);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(feedMemberRetrieveService).retrieveAccountFeeds(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(taskFeedItemRetrieveService).retrieveTaskFeedItems(TASK_ID, List.of(FEED_ID));
        inOrder.verify(integrationFeedRetrieveStrategyFactory).getStrategy(IntegrationProvider.GOOGLE);
        inOrder.verify(integrationFeedRetrieveStrategy).retrieveFeedItem(feedDto, FEED_ITEM_ID);
        inOrder.verify(taskFeedItemRetrieveService).retrieveTaskFeedItemCount(TASK_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_retrieve_no_feed_content_when_task_has_no_item_in_feeds_of_account() {
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(feedMemberRetrieveService.retrieveAccountFeeds(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of());
        when(taskFeedItemRetrieveService.retrieveTaskFeedItems(TASK_ID, List.of())).thenReturn(List.of());
        when(taskFeedItemRetrieveService.retrieveTaskFeedItemCount(TASK_ID)).thenReturn(1L);

        TaskFeedItemResponse response = taskFeedItemManager.retrieveTaskFeedItems(TASK_ID);

        assertThat(response.getTaskFeedItemListDto().getFeedContentItemList()).isEmpty();
        assertThat(response.getTaskFeedItemListDto().getTotalItemCount()).isEqualTo(1L);
        verifyNoInteractions(integrationFeedRetrieveStrategyFactory);
    }

    @Test
    void should_refuse_feed_item_retrieval_when_task_is_hidden_from_account() {
        TaskDto taskDto = buildTaskDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskFeedItemManager.retrieveTaskFeedItems(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(feedMemberRetrieveService, taskFeedItemRetrieveService, integrationFeedRetrieveStrategyFactory);
    }

    private TaskDto buildTaskDto() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        return taskDto;
    }
}
