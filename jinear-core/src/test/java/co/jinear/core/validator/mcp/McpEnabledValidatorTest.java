package co.jinear.core.validator.mcp;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.mcp.McpDisabledException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class McpEnabledValidatorTest extends BaseTest {

    private McpProperties mcpProperties;

    private McpEnabledValidator mcpEnabledValidator;

    @BeforeEach
    void setUp() {
        mcpProperties = new McpProperties();
        mcpProperties.setEnabled(Boolean.TRUE);
        mcpProperties.setResourceUrl("https://api.jinear.test/mcp");
        mcpEnabledValidator = new McpEnabledValidator(mcpProperties);
    }

    @Test
    void should_pass_when_mcp_is_on_and_has_a_resource_url() {
        mcpEnabledValidator.validateMcpIsEnabled();
    }

    @Test
    void should_throw_mcp_disabled_exception_when_mcp_is_off() {
        mcpProperties.setEnabled(Boolean.FALSE);

        assertThatThrownBy(() -> mcpEnabledValidator.validateMcpIsEnabled()).isInstanceOf(McpDisabledException.class);
    }

    @Test
    void should_throw_mcp_disabled_exception_when_the_switch_is_not_set() {
        mcpProperties.setEnabled(null);

        assertThatThrownBy(() -> mcpEnabledValidator.validateMcpIsEnabled()).isInstanceOf(McpDisabledException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void should_throw_mcp_disabled_exception_when_the_resource_url_is_missing(String resourceUrl) {
        mcpProperties.setResourceUrl(resourceUrl);

        assertThatThrownBy(() -> mcpEnabledValidator.validateMcpIsEnabled()).isInstanceOf(McpDisabledException.class);
    }
}
