package co.jinear.core.repository.task;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TaskFeedItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskFeedItemRepositoryTest extends BaseJpaTest {

    private static final String TASK_ID = "jpa-task-open-1";
    private static final String FEED_ID = "jpa-task-feed";
    private static final String PASSIVE_ID = "jpa-passive-new";

    @Autowired
    private TaskFeedItemRepository taskFeedItemRepository;

    @Test
    void should_retrieve_active_feed_items_of_the_task_in_the_feeds() {
        List<String> feedIds = List.of(FEED_ID, "jpa-task-feed-other");

        List<TaskFeedItem> taskFeedItems = taskFeedItemRepository.findAllByTaskIdAndFeedIdIsInAndPassiveIdIsNull(TASK_ID, feedIds);

        assertThat(taskFeedItems)
                .extracting(TaskFeedItem::getTaskFeedItemId)
                .containsExactlyInAnyOrder("jpa-task-feed-item-1", "jpa-task-feed-item-other-feed");
    }

    @Test
    void should_count_active_feed_items_of_the_task() {
        Long count = taskFeedItemRepository.countAllByTaskIdAndPassiveIdIsNull(TASK_ID);

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_make_only_active_feed_items_of_the_feed_passive() {
        taskFeedItemRepository.updateTaskFeedItemsAsPassive(FEED_ID, PASSIVE_ID);

        TaskFeedItem firstItem = testEntityManager.find(TaskFeedItem.class, "jpa-task-feed-item-1");
        TaskFeedItem itemOfOtherTask = testEntityManager.find(TaskFeedItem.class, "jpa-task-feed-item-2");
        TaskFeedItem removedItem = testEntityManager.find(TaskFeedItem.class, "jpa-task-feed-item-removed");
        TaskFeedItem itemOfOtherFeed = testEntityManager.find(TaskFeedItem.class, "jpa-task-feed-item-other-feed");
        assertThat(firstItem.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(itemOfOtherTask.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(removedItem.getPassiveId()).isEqualTo("jpa-passive-old");
        assertThat(itemOfOtherFeed.getPassiveId()).isNull();
    }
}
