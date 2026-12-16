package co.jinear.core.validator.oauth;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OauthEnabledValidatorTest extends BaseTest {

    private OauthProperties oauthProperties;
    private OauthEnabledValidator oauthEnabledValidator;

    @BeforeEach
    void setUp() {
        oauthProperties = new OauthProperties();
        oauthEnabledValidator = new OauthEnabledValidator(oauthProperties);
    }

    @Test
    void should_pass_when_oauth_is_enabled_and_has_an_issuer() {
        oauthProperties.setEnabled(Boolean.TRUE);
        oauthProperties.setIssuerUrl("https://api.jinear.test");

        oauthEnabledValidator.validateOauthIsEnabled();
    }

    @Test
    void should_throw_when_oauth_is_disabled() {
        oauthProperties.setEnabled(Boolean.FALSE);
        oauthProperties.setIssuerUrl("https://api.jinear.test");

        assertThatThrownBy(() -> oauthEnabledValidator.validateOauthIsEnabled())
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.disabled");
    }

    @Test
    void should_throw_when_the_enabled_flag_is_missing() {
        oauthProperties.setEnabled(null);
        oauthProperties.setIssuerUrl("https://api.jinear.test");

        assertThatThrownBy(() -> oauthEnabledValidator.validateOauthIsEnabled())
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.disabled");
    }

    @Test
    void should_throw_when_the_issuer_is_blank() {
        oauthProperties.setEnabled(Boolean.TRUE);
        oauthProperties.setIssuerUrl("  ");

        assertThatThrownBy(() -> oauthEnabledValidator.validateOauthIsEnabled())
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.disabled");
    }

    @Test
    void should_throw_when_the_issuer_is_missing() {
        oauthProperties.setEnabled(Boolean.TRUE);
        oauthProperties.setIssuerUrl(null);

        assertThatThrownBy(() -> oauthEnabledValidator.validateOauthIsEnabled())
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.disabled");
    }
}
