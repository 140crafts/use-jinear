package co.jinear.core.service.reminder.job;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.reminder.ReminderDto;
import co.jinear.core.model.dto.reminder.ReminderJobDto;
import co.jinear.core.model.enumtype.reminder.RepeatType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReminderJobDateCalculatorServiceTest extends BaseTest {

    private ReminderJobDateCalculatorService reminderJobDateCalculatorService;

    @BeforeEach
    void setUp() {
        reminderJobDateCalculatorService = new ReminderJobDateCalculatorService();
    }

    @ParameterizedTest
    @CsvSource({
            "HOURLY, 1",
            "DAILY, 24",
            "WEEKLY, 168",
            "BIWEEKLY, 336"
    })
    void should_add_the_hours_of_repeat_type_to_a_job_date_that_is_in_the_future(RepeatType repeatType, long hours) {
        ZonedDateTime jobDate = ZonedDateTime.now().plusYears(1).withNano(0);
        ReminderJobDto reminderJobDto = jobWith(repeatType, jobDate);

        Optional<ZonedDateTime> result = reminderJobDateCalculatorService.calculateNextDate(reminderJobDto);

        assertThat(result).contains(jobDate.plusHours(hours));
    }

    @ParameterizedTest
    @CsvSource({
            "MONTHLY, 1",
            "EVERY_3_MONTHS, 3",
            "EVERY_6_MONTHS, 6",
            "YEARLY, 12"
    })
    void should_add_the_months_of_repeat_type_to_a_job_date_that_is_in_the_future(RepeatType repeatType, long months) {
        ZonedDateTime jobDate = ZonedDateTime.now().plusYears(1).withNano(0);
        ReminderJobDto reminderJobDto = jobWith(repeatType, jobDate);

        Optional<ZonedDateTime> result = reminderJobDateCalculatorService.calculateNextDate(reminderJobDto);

        assertThat(result).contains(jobDate.plusMonths(months));
    }

    @Test
    void should_return_empty_when_reminder_does_not_repeat() {
        ReminderJobDto reminderJobDto = jobWith(RepeatType.NONE, ZonedDateTime.now().plusDays(1));

        Optional<ZonedDateTime> result = reminderJobDateCalculatorService.calculateNextDate(reminderJobDto);

        assertThat(result).isEmpty();
    }

    @Test
    void should_skip_dates_in_the_past_and_return_first_future_date() {
        ZonedDateTime jobDate = ZonedDateTime.now().minusDays(3).minusHours(1);
        ReminderJobDto reminderJobDto = jobWith(RepeatType.DAILY, jobDate);

        Optional<ZonedDateTime> result = reminderJobDateCalculatorService.calculateNextDate(reminderJobDto);

        assertThat(result).isPresent();
        ZonedDateTime nextDate = result.get();
        assertThat(nextDate).isAfter(ZonedDateTime.now().minusSeconds(1));
        assertThat(nextDate).isEqualTo(jobDate.plusDays(4));
    }

    @Test
    void should_throw_exception_when_job_has_no_reminder() {
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setDate(ZonedDateTime.now());

        assertThatThrownBy(() -> reminderJobDateCalculatorService.calculateNextDate(reminderJobDto))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_throw_exception_when_reminder_has_no_repeat_type() {
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setDate(ZonedDateTime.now());
        reminderJobDto.setReminder(new ReminderDto());

        assertThatThrownBy(() -> reminderJobDateCalculatorService.calculateNextDate(reminderJobDto))
                .isInstanceOf(BusinessException.class);
    }

    private ReminderJobDto jobWith(RepeatType repeatType, ZonedDateTime date) {
        ReminderDto reminderDto = new ReminderDto();
        reminderDto.setRepeatType(repeatType);
        ReminderJobDto reminderJobDto = new ReminderJobDto();
        reminderJobDto.setReminder(reminderDto);
        reminderJobDto.setDate(date);
        return reminderJobDto;
    }
}
