package co.jinear.core.converter.mcp;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.mcp.McpToolCallStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class McpToolCallStatusConverterTest extends BaseTest {

    private McpToolCallStatusConverter mcpToolCallStatusConverter;

    @BeforeEach
    void setUp() {
        mcpToolCallStatusConverter = new McpToolCallStatusConverter();
    }

    @ParameterizedTest
    @EnumSource(McpToolCallStatus.class)
    void should_round_trip_every_status_through_its_column_value(McpToolCallStatus status) {
        Integer column = mcpToolCallStatusConverter.convertToDatabaseColumn(status);

        McpToolCallStatus restored = mcpToolCallStatusConverter.convertToEntityAttribute(column);

        assertThat(column).isEqualTo(status.getValue());
        assertThat(restored).isEqualTo(status);
    }

    @Test
    void should_store_null_for_a_missing_status() {
        Integer column = mcpToolCallStatusConverter.convertToDatabaseColumn(null);

        assertThat(column).isNull();
    }

    @Test
    void should_return_null_for_an_unknown_column_value() {
        McpToolCallStatus status = mcpToolCallStatusConverter.convertToEntityAttribute(99);

        assertThat(status).isNull();
    }
}
