package co.jinear.core.converter.mention;

import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class MentionNotificationStateConverter implements AttributeConverter<MentionNotificationState, Integer> {

    @Override
    public Integer convertToDatabaseColumn(MentionNotificationState mentionNotificationState) {
        return Optional.ofNullable(mentionNotificationState).map(MentionNotificationState::getValue).orElse(null);
    }

    @Override
    public MentionNotificationState convertToEntityAttribute(Integer integer) {
        return Arrays.stream(MentionNotificationState.values())
                .filter(mentionNotificationState -> Objects.equals(mentionNotificationState.getValue(), integer))
                .findFirst()
                .orElse(null);
    }
}
