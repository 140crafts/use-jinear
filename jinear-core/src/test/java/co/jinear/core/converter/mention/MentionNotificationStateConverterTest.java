package co.jinear.core.converter.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class MentionNotificationStateConverterTest extends BaseTest {

    private MentionNotificationStateConverter mentionNotificationStateConverter;

    @BeforeEach
    void setUp() {
        mentionNotificationStateConverter = new MentionNotificationStateConverter();
    }

    @ParameterizedTest
    @EnumSource(MentionNotificationState.class)
    void should_round_trip_every_value_through_its_column_value(MentionNotificationState mentionNotificationState) {
        Integer column = mentionNotificationStateConverter.convertToDatabaseColumn(mentionNotificationState);

        MentionNotificationState restored = mentionNotificationStateConverter.convertToEntityAttribute(column);

        assertThat(column).isEqualTo(mentionNotificationState.getValue());
        assertThat(restored).isEqualTo(mentionNotificationState);
    }

    @Test
    void should_return_null_for_a_missing_and_an_unknown_value() {
        Integer column = mentionNotificationStateConverter.convertToDatabaseColumn(null);
        MentionNotificationState missing = mentionNotificationStateConverter.convertToEntityAttribute(null);
        MentionNotificationState unknown = mentionNotificationStateConverter.convertToEntityAttribute(99);

        assertThat(column).isNull();
        assertThat(missing).isNull();
        assertThat(unknown).isNull();
    }
}
