package co.jinear.core.converter.icon;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class AppIconEnumTypeConverterTest extends BaseTest {

    private final AppIconEnumTypeConverter converter = new AppIconEnumTypeConverter();

    @Test
    void should_convert_circle_to_one() {
        Integer circleDatabaseValue = converter.convertToDatabaseColumn(AppIconEnumType.CIRCLE);

        assertThat(circleDatabaseValue).isEqualTo(1);
    }

    @Test
    void should_convert_null_to_null_column() {
        Integer databaseValueOfNullIcon = converter.convertToDatabaseColumn(null);

        assertThat(databaseValueOfNullIcon).isNull();
    }

    @Test
    void should_convert_one_to_circle() {
        AppIconEnumType circleIcon = converter.convertToEntityAttribute(1);

        assertThat(circleIcon).isEqualTo(AppIconEnumType.CIRCLE);
    }

    @Test
    void should_convert_null_column_to_null() {
        AppIconEnumType iconOfNullColumn = converter.convertToEntityAttribute(null);

        assertThat(iconOfNullColumn).isNull();
    }

    @Test
    void should_convert_unknown_value_to_null() {
        AppIconEnumType iconOfUnknownValue = converter.convertToEntityAttribute(-1);

        assertThat(iconOfUnknownValue).isNull();
    }

    @ParameterizedTest
    @EnumSource(AppIconEnumType.class)
    void should_convert_every_icon_to_a_database_value_that_converts_back_to_the_same_icon(AppIconEnumType appIconEnumType) {
        Integer databaseValue = converter.convertToDatabaseColumn(appIconEnumType);
        AppIconEnumType iconOfDatabaseValue = converter.convertToEntityAttribute(databaseValue);

        assertThat(iconOfDatabaseValue).isEqualTo(appIconEnumType);
    }
}
