package co.jinear.core.validator.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleOAuthStateValidatorTest extends BaseTest {

    private static final String STATE_TOKEN = "state-token-1";
    private static final String OTHER_STATE_TOKEN = "state-token-2";

    private final GoogleOAuthStateValidator googleOAuthStateValidator = new GoogleOAuthStateValidator();

    @Test
    void should_pass_when_the_state_token_matches_the_cookie() {
        assertThatCode(() -> googleOAuthStateValidator.validateStateTokenMatchesCookie(STATE_TOKEN, STATE_TOKEN))
                .doesNotThrowAnyException();
    }

    @Test
    void should_refuse_when_the_state_token_does_not_match_the_cookie() {
        assertThatThrownBy(() -> googleOAuthStateValidator.validateStateTokenMatchesCookie(STATE_TOKEN, OTHER_STATE_TOKEN))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_when_the_browser_has_no_state_cookie() {
        assertThatThrownBy(() -> googleOAuthStateValidator.validateStateTokenMatchesCookie(STATE_TOKEN, null))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_when_the_state_has_no_state_token() {
        assertThatThrownBy(() -> googleOAuthStateValidator.validateStateTokenMatchesCookie(null, STATE_TOKEN))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_when_the_state_token_and_the_cookie_are_both_empty() {
        assertThatThrownBy(() -> googleOAuthStateValidator.validateStateTokenMatchesCookie("", ""))
                .isInstanceOf(NoAccessException.class);
    }
}
