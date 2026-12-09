package co.jinear.core.converter.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.entity.reminder.Reminder;
import co.jinear.core.model.entity.reminder.ReminderJob;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.vo.reminder.InitializeReminderJobVo;
import co.jinear.core.model.vo.reminder.ReminderInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderJobConverterTest extends BaseTest {

    private static final ZonedDateTime DATE = ZonedDateTime.parse("2027-03-01T09:00:00Z");

    private final ReminderJobConverter reminderJobConverter = Mappers.getMapper(ReminderJobConverter.class);

    @Test
    void should_map_initialize_vo_to_entity() {
        InitializeReminderJobVo vo = new InitializeReminderJobVo();
        vo.setReminderId("reminder-1");
        vo.setDate(DATE);
        vo.setReminderJobStatus(ReminderJobStatus.PENDING);

        ReminderJob result = reminderJobConverter.map(vo);

        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getDate()).isEqualTo(DATE);
        assertThat(result.getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
    }

    @Test
    void should_map_entity_to_dto() {
        ReminderJob reminderJob = new ReminderJob();
        reminderJob.setReminderJobId("job-1");
        reminderJob.setReminderId("reminder-1");
        reminderJob.setDate(DATE);
        reminderJob.setReminderJobStatus(ReminderJobStatus.COMPLETED);

        ReminderJobDto result = reminderJobConverter.map(reminderJob);

        assertThat(result.getReminderJobId()).isEqualTo("job-1");
        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getDate()).isEqualTo(DATE);
        assertThat(result.getReminderJobStatus()).isEqualTo(ReminderJobStatus.COMPLETED);
    }

    @Test
    void should_map_date_reminder_id_and_status_to_initialize_vo() {
        InitializeReminderJobVo result = reminderJobConverter.map(DATE, "reminder-1", ReminderJobStatus.PENDING);

        assertThat(result.getDate()).isEqualTo(DATE);
        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
    }

    @Test
    void should_build_pending_first_job_from_reminder_and_initial_remind_date() {
        Reminder reminder = new Reminder();
        reminder.setReminderId("reminder-1");
        ReminderInitializeVo reminderInitializeVo = new ReminderInitializeVo();
        reminderInitializeVo.setInitialRemindDate(DATE);

        InitializeReminderJobVo result = reminderJobConverter.map(reminder, reminderInitializeVo);

        assertThat(result.getReminderId()).isEqualTo("reminder-1");
        assertThat(result.getDate()).isEqualTo(DATE);
        assertThat(result.getReminderJobStatus()).isEqualTo(ReminderJobStatus.PENDING);
    }
}
