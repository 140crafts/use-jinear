package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.PendingTaskNotification;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.repository.task.PendingTaskNotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PendingTaskNotificationRepositoryTest extends BaseJpaTest {

    private static final Date NOW = new Date(1_800_000_000_000L);
    private static final Date LAST_CHANGED_BEFORE = secondsBeforeNow(30);
    private static final Date FIRST_CHANGED_BEFORE = secondsBeforeNow(300);
    private static final String TASK_ID = "jpa-task";
    private static final String OTHER_TASK_ID = "jpa-task-other";
    private static final String BOB = "jpa-account-bob";
    private static final String CEM = "jpa-account-cem";

    @Autowired
    private PendingTaskNotificationRepository pendingTaskNotificationRepository;

    @Test
    void should_find_each_change_of_a_task_without_a_recent_change_oldest_first() {
        String second = persist(TASK_ID, BOB, 40);
        String first = persist(TASK_ID, BOB, 60);

        assertThat(findIdsOfReadyNotifications()).containsExactly(first, second);
    }

    @Test
    void should_wait_while_the_task_is_being_changed() {
        persist(TASK_ID, BOB, 60);
        persist(TASK_ID, BOB, 10);

        assertThat(findIdsOfReadyNotifications()).isEmpty();
    }

    @Test
    void should_find_each_change_when_the_first_one_waited_for_the_maximum_time() {
        String first = persist(TASK_ID, BOB, 301);
        String second = persist(TASK_ID, BOB, 10);

        assertThat(findIdsOfReadyNotifications()).containsExactly(first, second);
    }

    @Test
    void should_not_mix_other_accounts_and_other_tasks() {
        String readyOfBob = persist(TASK_ID, BOB, 60);
        persist(TASK_ID, CEM, 60);
        persist(TASK_ID, CEM, 10);
        persist(OTHER_TASK_ID, BOB, 10);

        assertThat(findIdsOfReadyNotifications()).containsExactly(readyOfBob);
    }

    @Test
    void should_delete_only_the_given_rows() {
        String sent = persist(TASK_ID, BOB, 60);
        String arrivedLater = persist(TASK_ID, BOB, 50);

        pendingTaskNotificationRepository.deleteAllWithIds(List.of(sent));

        assertThat(findIdsOfReadyNotifications()).containsExactly(arrivedLater);
    }

    private List<String> findIdsOfReadyNotifications() {
        return pendingTaskNotificationRepository.findAllOfTasksLastChangedBeforeOrFirstChangedBefore(LAST_CHANGED_BEFORE, FIRST_CHANGED_BEFORE)
                .stream()
                .map(PendingTaskNotification::getPendingTaskNotificationId)
                .toList();
    }

    private String persist(String taskId, String accountId, int createdSecondsBeforeNow) {
        PendingTaskNotification pendingTaskNotification = new PendingTaskNotification();
        pendingTaskNotification.setTaskId(taskId);
        pendingTaskNotification.setAccountId(accountId);
        pendingTaskNotification.setWorkspaceActivityType(WorkspaceActivityType.EDIT_TASK_TITLE);
        pendingTaskNotification.setCreatedDate(secondsBeforeNow(createdSecondsBeforeNow));
        return testEntityManager.persistAndFlush(pendingTaskNotification).getPendingTaskNotificationId();
    }

    private static Date secondsBeforeNow(int seconds) {
        return new Date(NOW.getTime() - seconds * 1000L);
    }
}
