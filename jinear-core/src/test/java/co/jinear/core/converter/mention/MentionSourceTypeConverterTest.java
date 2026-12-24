package co.jinear.core.converter.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class MentionSourceTypeConverterTest extends BaseTest {

    private MentionSourceTypeConverter mentionSourceTypeConverter;

    @BeforeEach
    void setUp() {
        mentionSourceTypeConverter = new MentionSourceTypeConverter();
    }

    @ParameterizedTest
    @EnumSource(MentionSourceType.class)
    void should_round_trip_every_value_through_its_column_value(MentionSourceType mentionSourceType) {
        Integer column = mentionSourceTypeConverter.convertToDatabaseColumn(mentionSourceType);

        MentionSourceType restored = mentionSourceTypeConverter.convertToEntityAttribute(column);

        assertThat(column).isEqualTo(mentionSourceType.getValue());
        assertThat(restored).isEqualTo(mentionSourceType);
    }

    @Test
    void should_return_null_for_a_missing_and_an_unknown_value() {
        Integer column = mentionSourceTypeConverter.convertToDatabaseColumn(null);
        MentionSourceType missing = mentionSourceTypeConverter.convertToEntityAttribute(null);
        MentionSourceType unknown = mentionSourceTypeConverter.convertToEntityAttribute(99);

        assertThat(column).isNull();
        assertThat(missing).isNull();
        assertThat(unknown).isNull();
    }
}
