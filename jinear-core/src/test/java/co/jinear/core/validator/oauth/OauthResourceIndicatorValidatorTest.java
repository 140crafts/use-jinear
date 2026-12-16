package co.jinear.core.validator.oauth;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OauthResourceIndicatorValidatorTest extends BaseTest {

    private static final String RESOURCE = "https://api.jinear.test/mcp";
    private static final String ERROR_KEY = "oauth.error.invalid-grant";

    private OauthResourceIndicatorValidator oauthResourceIndicatorValidator;

    @BeforeEach
    void setUp() {
        McpProperties mcpProperties = new McpProperties();
        mcpProperties.setResourceUrl(RESOURCE);
        oauthResourceIndicatorValidator = new OauthResourceIndicatorValidator(mcpProperties);
    }

    @Test
    void should_pass_the_exact_resource() {
        oauthResourceIndicatorValidator.validateResourceMatches(RESOURCE, ERROR_KEY);
    }

    @Test
    void should_ignore_a_trailing_slash_case_and_surrounding_whitespace() {
        oauthResourceIndicatorValidator.validateResourceMatches(" HTTPS://API.jinear.test/mcp/ ", ERROR_KEY);
    }

    @Test
    void should_pass_when_no_resource_was_sent() {
        oauthResourceIndicatorValidator.validateResourceMatches(null, ERROR_KEY);
        oauthResourceIndicatorValidator.validateResourceMatches("", ERROR_KEY);
        oauthResourceIndicatorValidator.validateResourceMatches("   ", ERROR_KEY);
    }

    @Test
    void should_throw_with_the_given_key_for_another_resource() {
        assertThatThrownBy(() -> oauthResourceIndicatorValidator.validateResourceMatches("https://someone-else.test/mcp", ERROR_KEY))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ERROR_KEY);
    }

    @Test
    void should_throw_for_a_resource_that_only_shares_a_prefix() {
        assertThatThrownBy(() -> oauthResourceIndicatorValidator.validateResourceMatches(RESOURCE + "/other", "oauth.error.invalid-resource"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("oauth.error.invalid-resource");
    }
}
