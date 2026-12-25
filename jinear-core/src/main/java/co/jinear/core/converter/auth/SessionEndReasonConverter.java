package co.jinear.core.converter.auth;

import co.jinear.core.model.enumtype.auth.SessionEndReason;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class SessionEndReasonConverter implements AttributeConverter<SessionEndReason, Integer> {

    @Override
    public Integer convertToDatabaseColumn(SessionEndReason sessionEndReason) {
        return Optional.ofNullable(sessionEndReason).map(SessionEndReason::getValue).orElse(null);
    }

    @Override
    public SessionEndReason convertToEntityAttribute(Integer integer) {
        return Arrays.stream(SessionEndReason.values())
                .filter(sessionEndReason -> Objects.equals(sessionEndReason.getValue(), integer))
                .findFirst()
                .orElse(null);
    }
}
