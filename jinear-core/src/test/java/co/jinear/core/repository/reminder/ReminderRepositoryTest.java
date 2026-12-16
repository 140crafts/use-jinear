package co.jinear.core.repository.reminder;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.reminder.Reminder;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/reminder_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/reminder_repository_revert.sql")
class ReminderRepositoryTest extends BaseJpaTest {

    @Autowired
    private ReminderRepository reminderRepository;

    @Test
    void should_find_active_reminder_by_id_and_convert_its_enums() {
        Optional<Reminder> reminder = reminderRepository.findByReminderIdAndPassiveIdIsNull("jpa-rr-reminder-a");

        assertThat(reminder).isPresent();
        assertThat(reminder.get().getType()).isEqualTo(ReminderType.TASK);
        assertThat(reminder.get().getRepeatType()).isEqualTo(RepeatType.DAILY);
        assertThat(reminder.get().getOwnerId()).isEqualTo("jpa-rr-owner");
        assertThat(reminder.get().getRelatedObjectId()).isEqualTo("jpa-rr-task");
    }

    @Test
    void should_not_find_passive_reminder_by_id() {
        Optional<Reminder> reminder = reminderRepository.findByReminderIdAndPassiveIdIsNull("jpa-rr-reminder-old");

        assertThat(reminder).isEmpty();
    }

    @Test
    void should_not_find_unknown_reminder() {
        Optional<Reminder> reminder = reminderRepository.findByReminderIdAndPassiveIdIsNull("jpa-rr-missing");

        assertThat(reminder).isEmpty();
    }

    @Test
    void should_list_only_active_reminders_of_owner() {
        List<Reminder> reminders = reminderRepository.findAllByOwnerIdAndPassiveIdIsNull("jpa-rr-owner");

        assertThat(reminders)
                .extracting(Reminder::getReminderId)
                .containsExactlyInAnyOrder("jpa-rr-reminder-a", "jpa-rr-reminder-b");
    }

    @Test
    void should_return_empty_list_for_owner_without_reminders() {
        List<Reminder> reminders = reminderRepository.findAllByOwnerIdAndPassiveIdIsNull("jpa-rr-nobody");

        assertThat(reminders).isEmpty();
    }

    @Test
    void should_set_passive_id_of_active_reminder() {
        reminderRepository.updatePassiveId("jpa-rr-reminder-a", "jpa-rr-new-passive");

        Reminder reminder = testEntityManager.find(Reminder.class, "jpa-rr-reminder-a");
        Optional<Reminder> activeReminder = reminderRepository.findByReminderIdAndPassiveIdIsNull("jpa-rr-reminder-a");
        assertThat(reminder.getPassiveId()).isEqualTo("jpa-rr-new-passive");
        assertThat(activeReminder).isEmpty();
    }

    @Test
    void should_keep_existing_passive_id_when_reminder_is_passive_already() {
        reminderRepository.updatePassiveId("jpa-rr-reminder-old", "jpa-rr-new-passive");

        Reminder reminder = testEntityManager.find(Reminder.class, "jpa-rr-reminder-old");
        assertThat(reminder.getPassiveId()).isEqualTo("jpa-rr-passive");
    }

    @Test
    void should_not_touch_other_reminders_when_passive_id_is_set() {
        reminderRepository.updatePassiveId("jpa-rr-reminder-a", "jpa-rr-new-passive");

        Optional<Reminder> sameOwnerReminder = reminderRepository.findByReminderIdAndPassiveIdIsNull("jpa-rr-reminder-b");
        Optional<Reminder> otherOwnerReminder = reminderRepository.findByReminderIdAndPassiveIdIsNull("jpa-rr-reminder-other");
        assertThat(sameOwnerReminder).isPresent();
        assertThat(otherOwnerReminder).isPresent();
    }
}
