package co.jinear.core.system;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RandomHelperTest extends BaseTest {

    private static final int SAMPLE_SIZE = 1000;
    private static final String PASSWORD_PATTERN = "[A-Za-z0-9]{16}";
    private static final String EMAIL_CODE_PATTERN = "[1-9]\\d{5}";
    private static final String ULID_PATTERN = "[0-9a-z]{26}";
    private static final String URL_SAFE_TOKEN_PATTERN = "[A-Za-z0-9_-]{43}";

    @Test
    void should_generate_url_safe_token_of_thirty_two_random_bytes() {
        String token = RandomHelper.generateUrlSafeToken();

        assertThat(token).matches(URL_SAFE_TOKEN_PATTERN);
    }

    @Test
    void should_not_repeat_url_safe_tokens() {
        Set<String> tokens = Stream.generate(RandomHelper::generateUrlSafeToken)
                .limit(SAMPLE_SIZE)
                .collect(Collectors.toSet());

        assertThat(tokens).hasSize(SAMPLE_SIZE);
    }

    @Test
    void should_generate_random_password_of_sixteen_letters_and_digits() {
        String password = RandomHelper.generateRandomPassword();

        assertThat(password).matches(PASSWORD_PATTERN);
    }

    @Test
    void should_not_repeat_random_passwords() {
        Set<String> passwords = Stream.generate(RandomHelper::generateRandomPassword)
                .limit(SAMPLE_SIZE)
                .collect(Collectors.toSet());

        assertThat(passwords).hasSize(SAMPLE_SIZE);
    }

    @Test
    void should_generate_six_digit_email_code_without_leading_zero() {
        Set<String> emailCodes = Stream.generate(RandomHelper::generateEmailCode)
                .limit(SAMPLE_SIZE)
                .collect(Collectors.toSet());

        assertThat(emailCodes).allMatch(emailCode -> emailCode.matches(EMAIL_CODE_PATTERN));
    }

    @Test
    void should_generate_number_inside_inclusive_range() {
        Set<Integer> numbers = IntStream.range(0, SAMPLE_SIZE)
                .map(index -> RandomHelper.getRandomNumberInRange(1, 3))
                .boxed()
                .collect(Collectors.toSet());

        assertThat(numbers).containsExactlyInAnyOrder(1, 2, 3);
    }

    @Test
    void should_throw_exception_when_min_is_not_less_than_max() {
        assertThatThrownBy(() -> RandomHelper.getRandomNumberInRange(5, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("max must be greater than min");
        assertThatThrownBy(() -> RandomHelper.getRandomNumberInRange(6, 5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void should_generate_lower_case_ulid() {
        String ulid = RandomHelper.generateULID();

        assertThat(ulid).matches(ULID_PATTERN);
    }
}
