package co.jinear.core.repository.task;

import co.jinear.core.model.entity.task.PendingTaskNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;

public interface PendingTaskNotificationRepository extends JpaRepository<PendingTaskNotification, String> {

    @Query("""
            select pending from PendingTaskNotification pending
                where
                    pending.passiveId is null and
                    (
                        not exists (
                            select recent.pendingTaskNotificationId from PendingTaskNotification recent
                                where
                                    recent.taskId = pending.taskId and
                                    recent.accountId = pending.accountId and
                                    recent.passiveId is null and
                                    recent.createdDate >= :lastChangedBefore
                        ) or
                        exists (
                            select old.pendingTaskNotificationId from PendingTaskNotification old
                                where
                                    old.taskId = pending.taskId and
                                    old.accountId = pending.accountId and
                                    old.passiveId is null and
                                    old.createdDate < :firstChangedBefore
                        )
                    )
                order by pending.createdDate, pending.pendingTaskNotificationId
            """)
    List<PendingTaskNotification> findAllOfTasksLastChangedBeforeOrFirstChangedBefore(@Param("lastChangedBefore") Date lastChangedBefore,
                                                                                       @Param("firstChangedBefore") Date firstChangedBefore);

    @Modifying
    @Query("delete from PendingTaskNotification pending where pending.pendingTaskNotificationId in :pendingTaskNotificationIds")
    void deleteAllWithIds(@Param("pendingTaskNotificationIds") List<String> pendingTaskNotificationIds);
}
