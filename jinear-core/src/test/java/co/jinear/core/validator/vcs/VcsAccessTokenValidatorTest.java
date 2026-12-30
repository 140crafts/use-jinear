package co.jinear.core.validator.vcs;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VcsAccessTokenValidatorTest extends BaseTest {

    private final VcsAccessTokenValidator vcsAccessTokenValidator = new VcsAccessTokenValidator();

    @Test
    void should_accept_provider_tokens() {
        assertThatCode(() -> vcsAccessTokenValidator.validateFormat("glpat-a_B.1-2")).doesNotThrowAnyException();
        assertThatCode(() -> vcsAccessTokenValidator.validateFormat("github_pat_11AA_bb")).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"two words", "line\nbreak", "şifre", "carriage\r\nX-Header: 1"})
    void should_refuse_a_token_that_cannot_be_a_header_value_and_not_repeat_it(String accessToken) {
        assertThatThrownBy(() -> vcsAccessTokenValidator.validateFormat(accessToken))
                .isInstanceOf(BusinessException.class)
                .hasMessage("vcs.connection.token-malformed");
    }

    @Test
    void should_refuse_a_token_that_is_too_long() {
        String accessToken = "a".repeat(1025);

        assertThatThrownBy(() -> vcsAccessTokenValidator.validateFormat(accessToken))
                .isInstanceOf(BusinessException.class);
    }
}
