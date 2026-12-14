package co.jinear.core.system;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NormalizeHelperTest extends BaseTest {

    @Test
    void should_write_email_in_lower_case() {
        assertThat(NormalizeHelper.normalizeEmail("NewComer+Jinear@Jinear.TEST")).isEqualTo("newcomer+jinear@jinear.test");
    }

    @Test
    void should_write_email_in_lower_case_without_turkish_letter_rules_when_default_locale_is_turkish() {
        Locale defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertThat(NormalizeHelper.normalizeEmail("INFO@JINEAR.TEST")).isEqualTo("info@jinear.test");
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }

    @Test
    void should_remove_spaces_around_email() {
        assertThat(NormalizeHelper.normalizeEmail("  NewComer@Jinear.TEST \t")).isEqualTo("newcomer@jinear.test");
    }

    @Test
    void should_keep_missing_email_missing() {
        assertThat(NormalizeHelper.normalizeEmail(null)).isNull();
    }

    @Test
    void should_remove_accents_and_lowercase() {
        assertThat(NormalizeHelper.removeAccent("Çağdaş Ünal")).isEqualTo("cagdas unal");
    }

    @Test
    void should_keep_plain_text_when_removing_accents() {
        assertThat(NormalizeHelper.removeAccent("plain text 123")).isEqualTo("plain text 123");
    }

    @Test
    void should_remove_everything_but_letters_and_digits() {
        assertThat(NormalizeHelper.removeNonAlphaNumeric("Hello, World! 123")).isEqualTo("helloworld123");
    }

    @Test
    void should_remove_non_ascii_characters_after_decomposing_accents() {
        assertThat(NormalizeHelper.removeNonAscii("Héllo wörld ☃")).isEqualTo("hello world ");
    }

    @Test
    void should_keep_letters_digits_hyphen_underscore_and_dot_in_usernames() {
        assertThat(NormalizeHelper.removeUsernameNotAllowed("Jane_Doe-1.2")).isEqualTo("jane_doe-1.2");
    }

    @Test
    void should_remove_spaces_and_symbols_from_usernames() {
        assertThat(NormalizeHelper.removeUsernameNotAllowed("jane doe!#%&")).isEqualTo("janedoe");
    }

    @Test
    void should_remove_characters_between_digits_and_underscore_from_usernames() {
        assertThat(NormalizeHelper.removeUsernameNotAllowed("a:b;c<d=e>f?g@h")).isEqualTo("abcdefgh");
    }

    @Test
    void should_normalize_strictly_to_lowercase_letters_and_digits() {
        assertThat(NormalizeHelper.normalizeStrictly("Çağdaş Ünal-2_x!")).isEqualTo("cagdasunal2x");
    }

    @Test
    void should_normalize_a_username_keeping_allowed_symbols() {
        assertThat(NormalizeHelper.normalizeUsername("Çağdaş.Ünal_2 x!")).isEqualTo("cagdas.unal_2x");
    }

    @Test
    void should_replace_spaces_with_hyphens_when_normalizing_a_username() {
        assertThat(NormalizeHelper.normalizeUsernameReplaceSpaces("Jane Van Doe")).isEqualTo("jane-van-doe");
    }

    @Test
    void should_mask_every_character() {
        assertThat(NormalizeHelper.maskString("secret")).isEqualTo("******");
    }

    @Test
    void should_mask_an_empty_string_to_an_empty_string() {
        assertThat(NormalizeHelper.maskString("")).isEmpty();
    }

    @Test
    void should_mask_only_the_given_range() {
        assertThat(NormalizeHelper.maskBetweenChars("1234567890", 2, 6)).isEqualTo("12****7890");
    }

    @Test
    void should_not_mask_when_the_range_is_empty() {
        assertThat(NormalizeHelper.maskBetweenChars("1234", 2, 2)).isEqualTo("1234");
    }

    @Test
    void should_refuse_a_mask_range_beyond_the_string() {
        assertThatThrownBy(() -> NormalizeHelper.maskBetweenChars("123", 1, 9))
                .isInstanceOf(StringIndexOutOfBoundsException.class);
    }

    @Test
    void should_join_a_list_with_comma_and_space() {
        assertThat(NormalizeHelper.listToString(List.of("a", "b", "c"))).isEqualTo("a, b, c");
    }

    @Test
    void should_join_an_empty_list_to_an_empty_string() {
        assertThat(NormalizeHelper.listToString(List.of())).isEmpty();
    }
}
