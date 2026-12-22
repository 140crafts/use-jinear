package co.jinear.core.converter.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class SessionEndReasonConverterTest extends BaseTest {

    private SessionEndReasonConverter sessionEndReasonConverter;

    @BeforeEach
    void setUp() {
        sessionEndReasonConverter = new SessionEndReasonConverter();
    }

    @ParameterizedTest
    @EnumSource(SessionEndReason.class)
    void should_round_trip_every_end_reason_through_its_column_value(SessionEndReason sessionEndReason) {
        Integer column = sessionEndReasonConverter.convertToDatabaseColumn(sessionEndReason);

        SessionEndReason restored = sessionEndReasonConverter.convertToEntityAttribute(column);

        assertThat(column).isEqualTo(sessionEndReason.getValue());
        assertThat(restored).isEqualTo(sessionEndReason);
    }

    @Test
    void should_convert_the_missing_end_reason_of_an_active_session_in_both_directions() {
        Integer column = sessionEndReasonConverter.convertToDatabaseColumn(null);
        SessionEndReason sessionEndReason = sessionEndReasonConverter.convertToEntityAttribute(null);

        assertThat(column).isNull();
        assertThat(sessionEndReason).isNull();
    }

    @Test
    void should_return_null_for_an_unknown_column_value() {
        SessionEndReason sessionEndReason = sessionEndReasonConverter.convertToEntityAttribute(99);

        assertThat(sessionEndReason).isNull();
    }
}
