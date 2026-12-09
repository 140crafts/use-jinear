package co.jinear.core.converter.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.notification.NotificationEventState;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationEventStateTypeConverterTest extends BaseTest {

    private final NotificationEventStateTypeConverter converter = new NotificationEventStateTypeConverter();

    @Test
    void should_convert_every_value_to_its_stored_integer_and_back() {
        for (NotificationEventState value : NotificationEventState.values()) {
            Integer stored = converter.convertToDatabaseColumn(value);
            NotificationEventState restored = converter.convertToEntityAttribute(stored);

            assertThat(stored).isEqualTo(value.getValue());
            assertThat(restored).isEqualTo(value);
        }
    }

    @Test
    void should_convert_null_to_null_for_database_column() {
        Integer stored = converter.convertToDatabaseColumn(null);

        assertThat(stored).isNull();
    }

    @Test
    void should_convert_unknown_integer_to_null() {
        NotificationEventState restored = converter.convertToEntityAttribute(Integer.MAX_VALUE);

        assertThat(restored).isNull();
    }
}
