package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.sql.Time;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class DateHelperTest extends BaseTest {

    @Test
    void should_format_a_date_for_file_names() {
        assertThat(DateHelper.getFileDate(date("2026-03-09 14:05:07"))).isEqualTo("2026_03_09_14_05_07");
    }

    @Test
    void should_format_a_date_in_the_mysql_pattern() {
        assertThat(DateHelper.toMySQLDateFormat(date("2026-03-09 14:05:07"))).isEqualTo("2026-03-09 14:05:07");
    }

    @Test
    void should_format_a_null_date_as_null() {
        assertThat(DateHelper.formatDate("yyyy", null)).isNull();
        assertThat(DateHelper.toMySQLDateFormat(null)).isNull();
    }

    @Test
    void should_parse_a_mysql_date() {
        Date parsed = DateHelper.parseAsMySQLDate("2026-03-09 14:05:07");

        assertThat(DateHelper.toMySQLDateFormat(parsed)).isEqualTo("2026-03-09 14:05:07");
    }

    @Test
    void should_parse_a_blank_mysql_date_as_null() {
        assertThat(DateHelper.parseAsMySQLDate(null)).isNull();
        assertThat(DateHelper.parseAsMySQLDate("")).isNull();
        assertThat(DateHelper.parseAsMySQLDate("   ")).isNull();
    }

    @Test
    void should_parse_text_that_does_not_match_the_pattern_as_null() {
        assertThat(DateHelper.parseDate("yyyy-MM-dd", "not a date")).isNull();
    }

    @Test
    void should_convert_a_date_string_to_millis() {
        Long millis = DateHelper.getDateStringToMillis("2026-03-09");

        assertThat(millis).isEqualTo(date("2026-03-09 00:00:00").getTime());
    }

    @Test
    void should_answer_the_current_time_when_the_date_string_is_invalid() {
        long before = System.currentTimeMillis();

        Long millis = DateHelper.getDateStringToMillis("invalid");

        assertThat(millis).isBetween(before, System.currentTimeMillis());
    }

    @Test
    void should_convert_millis_to_a_date_string_in_the_baghdad_zone() {
        long millis = ZonedDateTime.parse("2026-03-09T21:30:00Z").toInstant().toEpochMilli();

        assertThat(DateHelper.getMillisToDateString(millis)).isEqualTo("2026-03-10");
    }

    @Test
    void should_answer_today_in_the_given_offset_with_a_date_pattern() {
        assertThat(DateHelper.getTodayDate("+0300")).matches("\\d{4}-\\d{2}-\\d{2}");
    }

    @Test
    void should_use_the_plus_three_offset_when_no_offset_is_given() {
        assertThat(DateHelper.getTodayDate(null)).isEqualTo(DateHelper.getTodayDate("+0300"));
    }

    @Test
    void should_add_and_subtract_days() {
        Date base = date("2026-03-09 10:00:00");

        assertThat(DateHelper.toMySQLDateFormat(DateHelper.addDays(base, 3))).isEqualTo("2026-03-12 10:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.substractDays(base, 10))).isEqualTo("2026-02-27 10:00:00");
    }

    @Test
    void should_add_hours_minutes_and_seconds() {
        Date base = date("2026-03-09 10:00:00");

        assertThat(DateHelper.toMySQLDateFormat(DateHelper.addHours(base, 5))).isEqualTo("2026-03-09 15:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.addMinutes(base, 75))).isEqualTo("2026-03-09 11:15:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.addSeconds(base, 90))).isEqualTo("2026-03-09 10:01:30");
    }

    @Test
    void should_subtract_minutes_and_seconds() {
        Date base = date("2026-03-09 10:00:00");

        assertThat(DateHelper.toMySQLDateFormat(DateHelper.substractMinutes(base, 30))).isEqualTo("2026-03-09 09:30:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.substractSeconds(base, 30))).isEqualTo("2026-03-09 09:59:30");
    }

    @Test
    void should_read_hour_minute_and_second() {
        Date base = date("2026-03-09 14:05:07");

        assertThat(DateHelper.getHour(base)).isEqualTo(14);
        assertThat(DateHelper.getMinute(base)).isEqualTo(5);
        assertThat(DateHelper.getSecond(base)).isEqualTo(7);
    }

    @Test
    void should_set_hour_minute_and_second_and_clear_millis() {
        Date base = new Date(date("2026-03-09 10:00:00").getTime() + 123);

        Date changed = DateHelper.setHourMinuteSecond(base, 23, 59, 58);

        assertThat(DateHelper.toMySQLDateFormat(changed)).isEqualTo("2026-03-09 23:59:58");
        assertThat(changed.getTime() % 1000).isZero();
    }

    @Test
    void should_set_hour_minute_and_second_of_null_as_null() {
        assertThat(DateHelper.setHourMinuteSecond(null, 1, 2, 3)).isNull();
    }

    @Test
    void should_count_whole_days_between_two_dates() {
        assertThat(DateHelper.dayDiff(date("2026-03-09 10:00:00"), date("2026-03-12 09:00:00"))).isEqualTo(2);
        assertThat(DateHelper.dayDiff(date("2026-03-09 10:00:00"), date("2026-03-12 10:00:00"))).isEqualTo(3);
        assertThat(DateHelper.dayDiff(date("2026-03-12 10:00:00"), date("2026-03-09 10:00:00"))).isEqualTo(-3);
    }

    @Test
    void should_count_millis_between_two_dates() {
        assertThat(DateHelper.millisDiff(date("2026-03-09 10:00:00"), date("2026-03-09 10:00:02"))).isEqualTo(2000L);
    }

    @Test
    void should_tell_whether_two_dates_are_on_the_same_day() {
        assertThat(DateHelper.isSameDay(date("2026-03-09 00:00:01"), date("2026-03-09 23:59:59"))).isTrue();
        assertThat(DateHelper.isSameDay(date("2026-03-09 23:59:59"), date("2026-03-10 00:00:00"))).isFalse();
        assertThat(DateHelper.isSameDay(null, date("2026-03-09 10:00:00"))).isFalse();
        assertThat(DateHelper.isSameDay(date("2026-03-09 10:00:00"), null)).isFalse();
    }

    @Test
    void should_tell_whether_two_dates_have_the_same_day_number() {
        assertThat(DateHelper.hasSameDayNumber(date("2026-03-09 08:00:00"), date("2026-03-09 20:00:00"))).isTrue();
        assertThat(DateHelper.hasSameDayNumber(date("2026-03-09 08:00:00"), date("2026-03-10 08:00:00"))).isFalse();
        assertThat(DateHelper.hasSameDayNumber(null, date("2026-03-09 08:00:00"))).isFalse();
        assertThat(DateHelper.hasSameDayNumber(date("2026-03-09 08:00:00"), null)).isFalse();
    }

    @Test
    void should_move_to_the_previous_week_day() {
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getPreviousWeekDay(date("2026-03-11 10:00:00")))).isEqualTo("2026-03-10 10:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getPreviousWeekDay(date("2026-03-09 10:00:00")))).isEqualTo("2026-03-06 10:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getPreviousWeekDay(date("2026-03-08 10:00:00")))).isEqualTo("2026-03-06 10:00:00");
    }

    @Test
    void should_find_month_boundaries() {
        Date base = date("2026-03-15 10:30:00");

        assertThat(DateHelper.toMySQLDateFormat(DateHelper.firstDayOfThisMonth(base))).isEqualTo("2026-03-01 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.lastDayOfThisMonth(base))).isEqualTo("2026-03-31 23:59:59");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.firstDayOfNextMonth(base))).isEqualTo("2026-04-01 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.firstDayOfPreviousMonth(base))).isEqualTo("2026-02-01 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.lastDayOfPreviousMonth(base))).isEqualTo("2026-02-28 23:59:59");
    }

    @Test
    void should_find_month_boundaries_around_the_year_end() {
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.firstDayOfNextMonth(date("2026-12-20 10:00:00")))).isEqualTo("2027-01-01 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.lastDayOfPreviousMonth(date("2027-01-20 10:00:00")))).isEqualTo("2026-12-31 23:59:59");
    }

    @Test
    void should_find_the_last_day_of_a_leap_february() {
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.lastDayOfThisMonth(date("2028-02-10 10:00:00")))).isEqualTo("2028-02-29 23:59:59");
    }

    @Test
    void should_find_the_beginning_and_end_of_a_day() {
        Date base = date("2026-03-09 14:05:07");

        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getBeginningOfDay(base))).isEqualTo("2026-03-09 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getEndOfDay(base))).isEqualTo("2026-03-09 23:59:59");
        assertThat(DateHelper.getBeginningOfDay(null)).isNull();
        assertThat(DateHelper.getEndOfDay(null)).isNull();
    }

    @Test
    void should_find_the_beginning_and_end_of_the_current_day() {
        String today = DateHelper.formatDate("yyyy-MM-dd", DateHelper.now());

        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getBeginningOfCurrentDay())).isEqualTo(today + " 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getEndOfCurrentDay())).isEqualTo(today + " 23:59:59");
    }

    @Test
    void should_count_the_past_days_of_the_current_month() {
        Integer expected = Integer.valueOf(DateHelper.formatDate("dd", DateHelper.now())) - 1;

        assertThat(DateHelper.getPastDayCountOfCurrentMonth()).isEqualTo(expected);
    }

    @Test
    void should_number_the_days_of_the_week_from_sunday() {
        assertThat(DateHelper.getDayNumber(date("2026-03-08 10:00:00"))).isEqualTo(1);
        assertThat(DateHelper.getDayNumber(date("2026-03-09 10:00:00"))).isEqualTo(2);
        assertThat(DateHelper.getDayNumber(date("2026-03-14 10:00:00"))).isEqualTo(7);
    }

    @Test
    void should_find_the_beginning_of_the_week_on_monday() {
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getBeginningOfWeek(date("2026-03-11 14:05:07")))).isEqualTo("2026-03-09 00:00:00");
        assertThat(DateHelper.toMySQLDateFormat(DateHelper.getBeginningOfWeek(date("2026-03-09 00:00:01")))).isEqualTo("2026-03-09 00:00:00");
    }

    @Test
    void should_sum_hours_and_minutes_of_a_time() {
        assertThat(DateHelper.getTotalMinutes(Time.valueOf("02:30:00"))).isEqualTo(150);
        assertThat(DateHelper.getTotalMinutes(Time.valueOf("00:00:00"))).isZero();
    }

    @Test
    void should_convert_a_date_to_a_zoned_date_time_in_the_system_zone() {
        Date base = date("2026-03-09 14:05:07");

        ZonedDateTime zoned = DateHelper.toZonedDateTime(base);

        assertThat(zoned.toInstant()).isEqualTo(base.toInstant());
        assertThat(zoned.getZone()).isEqualTo(ZoneId.systemDefault());
    }

    @Test
    void should_format_a_zoned_date_time_with_its_offset() {
        ZonedDateTime zoned = ZonedDateTime.parse("2026-03-09T10:15:30+03:00");

        assertThat(DateHelper.formatIsoDatePattern(zoned)).isEqualTo("2026-03-09T10:15:30+03:00");
    }

    @Test
    void should_format_a_null_zoned_date_time_as_null() {
        assertThat(DateHelper.formatIsoDatePattern(null)).isNull();
    }

    private Date date(String mysqlDate) {
        return DateHelper.parseAsMySQLDate(mysqlDate);
    }
}
