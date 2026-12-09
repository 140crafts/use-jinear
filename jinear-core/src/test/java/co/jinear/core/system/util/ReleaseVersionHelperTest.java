package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReleaseVersionHelperTest extends BaseTest {

    @Test
    void should_recognize_only_release_tags() {
        assertThat(ReleaseVersionHelper.isRelease("v0.1.1681")).isTrue();
        assertThat(ReleaseVersionHelper.isRelease("v1.2")).isTrue();
        assertThat(ReleaseVersionHelper.isRelease("ab5df1ab")).isFalse();
        assertThat(ReleaseVersionHelper.isRelease("dev")).isFalse();
        assertThat(ReleaseVersionHelper.isRelease("0.1.1681")).isFalse();
        assertThat(ReleaseVersionHelper.isRelease("v0.1.1681-rc1")).isFalse();
        assertThat(ReleaseVersionHelper.isRelease(null)).isFalse();
    }

    @Test
    void should_compare_segments_as_numbers() {
        assertThat(ReleaseVersionHelper.isNewer("v0.1.1700", "v0.1.999")).isTrue();
        assertThat(ReleaseVersionHelper.isNewer("v0.1.999", "v0.1.1700")).isFalse();
        assertThat(ReleaseVersionHelper.isNewer("v0.2.0", "v0.1.9999")).isTrue();
        assertThat(ReleaseVersionHelper.isNewer("v0.1.1.1", "v0.1.1")).isTrue();
        assertThat(ReleaseVersionHelper.isNewer("v0.1.1681", "v0.1.1681")).isFalse();
    }

    @Test
    void should_never_call_a_non_release_newer() {
        assertThat(ReleaseVersionHelper.isNewer("ab5df1ab", "v0.1.1")).isFalse();
        assertThat(ReleaseVersionHelper.isNewer("v0.1.1", "dev")).isFalse();
        assertThat(ReleaseVersionHelper.isNewer(null, "v0.1.1")).isFalse();
    }

    @Test
    void should_treat_missing_trailing_segments_as_zero() {
        assertThat(ReleaseVersionHelper.isNewer("v1.0", "v1.0.0")).isFalse();
        assertThat(ReleaseVersionHelper.isNewer("v1.0.0", "v1.0")).isFalse();
        assertThat(ReleaseVersionHelper.isNewer("v1.0.1", "v1.0")).isTrue();
    }

    @Test
    void should_refuse_a_version_with_too_many_digits_in_a_segment() {
        assertThat(ReleaseVersionHelper.isRelease("v1234567890.1")).isFalse();
        assertThat(ReleaseVersionHelper.isRelease("v123456789.1")).isTrue();
    }
}
