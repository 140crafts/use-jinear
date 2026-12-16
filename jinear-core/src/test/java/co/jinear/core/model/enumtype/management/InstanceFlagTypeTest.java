package co.jinear.core.model.enumtype.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstanceFlagTypeTest extends BaseTest {

    @Test
    void should_parse_true_and_false_text_as_booleans() {
        assertThat(InstanceFlagType.MCP_SERVER.parse("true")).isEqualTo(Boolean.TRUE);
        assertThat(InstanceFlagType.MCP_SERVER.parse("TRUE")).isEqualTo(Boolean.TRUE);
        assertThat(InstanceFlagType.MCP_SERVER.parse("false")).isEqualTo(Boolean.FALSE);
    }

    @Test
    void should_parse_any_other_text_as_false() {
        assertThat(InstanceFlagType.MCP_SERVER.parse("yes")).isEqualTo(Boolean.FALSE);
        assertThat(InstanceFlagType.MCP_SERVER.parse(null)).isEqualTo(Boolean.FALSE);
    }

    @Test
    void should_format_a_boolean_as_text() {
        assertThat(InstanceFlagType.MCP_SERVER.format(Boolean.TRUE)).isEqualTo("true");
        assertThat(InstanceFlagType.MCP_SERVER.format(Boolean.FALSE)).isEqualTo("false");
    }

    @Test
    void should_refuse_to_format_a_value_of_another_type() {
        assertThatThrownBy(() -> InstanceFlagType.MCP_SERVER.format("true"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");
    }

    @Test
    void should_refuse_to_format_a_null_value() {
        assertThatThrownBy(() -> InstanceFlagType.MCP_SERVER.format(null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_keep_unique_database_values() {
        long distinctValues = Arrays.stream(InstanceFlagType.values())
                .map(InstanceFlagType::getValue)
                .distinct()
                .count();

        assertThat(distinctValues).isEqualTo(InstanceFlagType.values().length);
    }
}
