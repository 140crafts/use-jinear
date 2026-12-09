package co.jinear.core.converter.reminder;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskReminderTypeConverter;
import co.jinear.core.model.enumtype.reminder.ReminderJobStatus;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import co.jinear.core.model.enumtype.task.TaskReminderType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderEnumConvertersTest extends BaseTest {

    private final ReminderTypeConverter reminderTypeConverter = new ReminderTypeConverter();
    private final RepeatTypeConverter repeatTypeConverter = new RepeatTypeConverter();
    private final ReminderJobStatusConverter reminderJobStatusConverter = new ReminderJobStatusConverter();
    private final TaskReminderTypeConverter taskReminderTypeConverter = new TaskReminderTypeConverter();

    @ParameterizedTest
    @EnumSource(ReminderType.class)
    void should_round_trip_reminder_type(ReminderType reminderType) {
        Integer column = reminderTypeConverter.convertToDatabaseColumn(reminderType);

        assertThat(column).isEqualTo(reminderType.getValue());
        assertThat(reminderTypeConverter.convertToEntityAttribute(column)).isEqualTo(reminderType);
    }

    @ParameterizedTest
    @EnumSource(RepeatType.class)
    void should_round_trip_repeat_type(RepeatType repeatType) {
        Integer column = repeatTypeConverter.convertToDatabaseColumn(repeatType);

        assertThat(column).isEqualTo(repeatType.getValue());
        assertThat(repeatTypeConverter.convertToEntityAttribute(column)).isEqualTo(repeatType);
    }

    @ParameterizedTest
    @EnumSource(ReminderJobStatus.class)
    void should_round_trip_reminder_job_status(ReminderJobStatus reminderJobStatus) {
        Integer column = reminderJobStatusConverter.convertToDatabaseColumn(reminderJobStatus);

        assertThat(column).isEqualTo(reminderJobStatus.getValue());
        assertThat(reminderJobStatusConverter.convertToEntityAttribute(column)).isEqualTo(reminderJobStatus);
    }

    @ParameterizedTest
    @EnumSource(TaskReminderType.class)
    void should_round_trip_task_reminder_type(TaskReminderType taskReminderType) {
        Integer column = taskReminderTypeConverter.convertToDatabaseColumn(taskReminderType);

        assertThat(column).isEqualTo(taskReminderType.getValue());
        assertThat(taskReminderTypeConverter.convertToEntityAttribute(column)).isEqualTo(taskReminderType);
    }

    @Test
    void should_convert_null_enum_to_null_column() {
        assertThat(reminderTypeConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(repeatTypeConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(reminderJobStatusConverter.convertToDatabaseColumn(null)).isNull();
        assertThat(taskReminderTypeConverter.convertToDatabaseColumn(null)).isNull();
    }

    @Test
    void should_convert_unknown_column_value_to_null() {
        assertThat(reminderTypeConverter.convertToEntityAttribute(99)).isNull();
        assertThat(repeatTypeConverter.convertToEntityAttribute(99)).isNull();
        assertThat(reminderJobStatusConverter.convertToEntityAttribute(99)).isNull();
        assertThat(taskReminderTypeConverter.convertToEntityAttribute(99)).isNull();
    }

    @Test
    void should_store_job_status_values_that_match_the_database_remarks() {
        assertThat(reminderJobStatusConverter.convertToDatabaseColumn(ReminderJobStatus.PENDING)).isEqualTo(0);
        assertThat(reminderJobStatusConverter.convertToDatabaseColumn(ReminderJobStatus.COMPLETED)).isEqualTo(1);
        assertThat(reminderJobStatusConverter.convertToDatabaseColumn(ReminderJobStatus.CANCELLED)).isEqualTo(-1);
        assertThat(reminderJobStatusConverter.convertToDatabaseColumn(ReminderJobStatus.FAILED)).isEqualTo(-2);
    }
}
