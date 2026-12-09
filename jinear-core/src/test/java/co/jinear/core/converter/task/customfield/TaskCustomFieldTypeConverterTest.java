package co.jinear.core.converter.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class TaskCustomFieldTypeConverterTest extends BaseTest {

    private TaskCustomFieldTypeConverter converter;

    @BeforeEach
    void setUp() {
        converter = new TaskCustomFieldTypeConverter();
    }

    @ParameterizedTest
    @EnumSource(TaskCustomFieldType.class)
    void should_convert_type_to_column_and_back(TaskCustomFieldType type) {
        Integer column = converter.convertToDatabaseColumn(type);
        TaskCustomFieldType attribute = converter.convertToEntityAttribute(column);

        assertThat(column).isEqualTo(type.getValue());
        assertThat(attribute).isEqualTo(type);
    }

    @Test
    void should_convert_null_type_to_null_column() {
        Integer databaseValueOfNullType = converter.convertToDatabaseColumn(null);

        assertThat(databaseValueOfNullType).isNull();
    }

    @Test
    void should_convert_null_column_to_null_type() {
        TaskCustomFieldType fieldTypeOfNullValue = converter.convertToEntityAttribute(null);

        assertThat(fieldTypeOfNullValue).isNull();
    }

    @Test
    void should_convert_unknown_column_to_null_type() {
        TaskCustomFieldType fieldTypeOfUnknownValue = converter.convertToEntityAttribute(99);

        assertThat(fieldTypeOfUnknownValue).isNull();
    }
}
