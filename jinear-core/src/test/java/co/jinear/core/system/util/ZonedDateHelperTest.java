package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ZonedDateHelperTest extends BaseTest {

    @Test
    void should_write_a_precise_date_in_utc_whatever_zone_it_was_read_in() {
        ZonedDateTime istanbul = ZonedDateTime.parse("2026-11-11T18:00:00+03:00[Europe/Istanbul]");

        String formatted = ZonedDateHelper.formatWithDateTimeFormat5(istanbul);

        assertThat(formatted).isEqualTo("2026-11-11T15:00:00Z");
    }

    @Test
    void should_write_a_utc_date_unchanged() {
        ZonedDateTime utc = ZonedDateTime.parse("2026-11-11T15:00:00Z");

        String formatted = ZonedDateHelper.formatWithDateTimeFormat5(utc);

        assertThat(formatted).isEqualTo("2026-11-11T15:00:00Z");
    }

    @Test
    void should_format_with_the_other_patterns() {
        ZonedDateTime date = ZonedDateTime.parse("2026-11-11T15:30:00Z");

        assertThat(ZonedDateHelper.formatWithDateTimeFormat1(date)).isEqualTo("(15:30 11.11.2026)");
        assertThat(ZonedDateHelper.formatWithDateTimeFormat2(date)).isEqualTo("11.11.2026");
        assertThat(ZonedDateHelper.formatWithDateTimeFormat3(date)).isEqualTo("11.11.2026 15:30");
        assertThat(ZonedDateHelper.formatWithDateTimeFormat4(date)).isEqualTo("2026-11-11");
    }

    @Test
    void should_move_a_date_to_the_given_zone_keeping_the_instant() {
        ZonedDateTime utc = ZonedDateTime.parse("2026-11-11T15:00:00Z");

        ZonedDateTime istanbul = ZonedDateHelper.atTimeZone(utc, "Europe/Istanbul");

        assertThat(istanbul.getZone()).isEqualTo(ZoneId.of("Europe/Istanbul"));
        assertThat(istanbul.toInstant()).isEqualTo(utc.toInstant());
        assertThat(istanbul.getHour()).isEqualTo(18);
    }

    @Test
    void should_move_a_date_to_the_system_zone_when_the_zone_is_null() {
        ZonedDateTime utc = ZonedDateTime.parse("2026-11-11T15:00:00Z");

        ZonedDateTime moved = ZonedDateHelper.atTimeZone(utc, null);

        assertThat(moved.getZone()).isEqualTo(ZoneId.systemDefault());
        assertThat(moved.toInstant()).isEqualTo(utc.toInstant());
    }

    @Test
    void should_read_a_valid_zone_id() {
        ZoneId zoneId = ZonedDateHelper.zoneIdOrUtc("Europe/Istanbul");

        assertThat(zoneId).isEqualTo(ZoneId.of("Europe/Istanbul"));
    }

    @Test
    void should_fall_back_to_utc_when_the_zone_is_null_blank_or_unreadable() {
        assertThat(ZonedDateHelper.zoneIdOrUtc(null)).isEqualTo(ZoneOffset.UTC);
        assertThat(ZonedDateHelper.zoneIdOrUtc("  ")).isEqualTo(ZoneOffset.UTC);
        assertThat(ZonedDateHelper.zoneIdOrUtc("Not/AZone")).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void should_keep_the_id_of_a_region_zone() {
        String ianaZoneId = ZonedDateHelper.ianaZoneIdOf(ZoneId.of("Europe/Istanbul"));

        assertThat(ianaZoneId).isEqualTo("Europe/Istanbul");
    }

    @Test
    void should_map_a_fixed_whole_hour_offset_to_an_etc_zone_with_posix_sign() {
        assertThat(ZonedDateHelper.ianaZoneIdOf(ZoneOffset.ofHours(3))).isEqualTo("Etc/GMT-3");
        assertThat(ZonedDateHelper.ianaZoneIdOf(ZoneOffset.ofHours(-5))).isEqualTo("Etc/GMT+5");
    }

    @Test
    void should_map_utc_and_half_hour_offsets_to_utc() {
        assertThat(ZonedDateHelper.ianaZoneIdOf(ZoneOffset.UTC)).isEqualTo("UTC");
        assertThat(ZonedDateHelper.ianaZoneIdOf(ZoneOffset.ofHoursMinutes(5, 30))).isEqualTo("UTC");
    }

    @Test
    void should_parse_an_iso_date_time() {
        ZonedDateTime parsed = ZonedDateHelper.parseIsoDateTime("2026-11-11T18:00:00+03:00");

        assertThat(parsed.toInstant()).isEqualTo(ZonedDateTime.parse("2026-11-11T15:00:00Z").toInstant());
    }

    @Test
    void should_parse_a_date_in_the_given_zone() {
        ZonedDateTime parsed = ZonedDateHelper.parseWithDateTimeFormat4("2026-11-11", "Europe/Istanbul");

        assertThat(parsed.getZone()).isEqualTo(ZoneId.of("Europe/Istanbul"));
        assertThat(parsed.toLocalDate()).hasToString("2026-11-11");
    }

    @Test
    void should_parse_a_date_as_midnight_of_the_given_zone() {
        ZonedDateTime parsed = ZonedDateHelper.parseWithDateTimeFormat4("2026-03-01", "America/Los_Angeles");

        assertThat(parsed).isEqualTo(LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.of("America/Los_Angeles")));
    }
}
