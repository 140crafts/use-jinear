package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.notification.NotificationTarget;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/notification_target_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/notification_target_repository_revert.sql")
class NotificationTargetRepositoryTest extends BaseJpaTest {

    @Autowired
    private NotificationTargetRepository notificationTargetRepository;

    @Test
    void should_find_newest_active_target_of_the_session() {
        Optional<NotificationTarget> result = notificationTargetRepository.findFirstBySessionInfoIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-session");

        assertThat(result).isPresent();
        assertThat(result.get().getNotificationTargetId()).isEqualTo("jpa-target-new");
    }

    @Test
    void should_find_target_by_session_and_external_id_ignoring_deleted_targets() {
        Optional<NotificationTarget> active = notificationTargetRepository.findFirstBySessionInfoIdAndExternalTargetIdAndPassiveIdIsNull("jpa-session", "jpa-token-1");
        Optional<NotificationTarget> deleted = notificationTargetRepository.findFirstBySessionInfoIdAndExternalTargetIdAndPassiveIdIsNull("jpa-session", "jpa-token-3");
        Optional<NotificationTarget> otherSession = notificationTargetRepository.findFirstBySessionInfoIdAndExternalTargetIdAndPassiveIdIsNull("jpa-session-other", "jpa-token-1");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
        assertThat(otherSession).isEmpty();
    }

    @Test
    void should_list_active_targets_of_the_account_newest_first() {
        List<NotificationTarget> result = notificationTargetRepository.findAllByAccountIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-account", PageRequest.of(0, 10));

        assertThat(result)
                .extracting(NotificationTarget::getNotificationTargetId)
                .containsExactly("jpa-target-new", "jpa-target-old");
    }

    @Test
    void should_mark_all_active_targets_of_the_account_as_passive_without_touching_others() {
        notificationTargetRepository.updateAllByAccountId("jpa-account", "jpa-passive-new");

        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-old").getPassiveId()).isEqualTo("jpa-passive-new");
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-new").getPassiveId()).isEqualTo("jpa-passive-new");
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-deleted").getPassiveId()).isEqualTo("jpa-passive");
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-other-account").getPassiveId()).isNull();
    }

    @Test
    void should_mark_all_active_targets_of_the_sessions_as_passive_without_touching_others() {
        List<String> sessionInfoIds = List.of("jpa-session", "jpa-session-other");

        notificationTargetRepository.updateAllBySessionInfoIds("jpa-account", sessionInfoIds, "jpa-passive-new");

        assertThat(notificationTargetRepository.existsByAccountIdAndSessionInfoIdInAndPassiveIdIsNull("jpa-account", sessionInfoIds)).isFalse();
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-old").getPassiveId()).isEqualTo("jpa-passive-new");
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-new").getPassiveId()).isEqualTo("jpa-passive-new");
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-deleted").getPassiveId()).isEqualTo("jpa-passive");
        assertThat(testEntityManager.find(NotificationTarget.class, "jpa-target-other-account").getPassiveId()).isNull();
    }
}
