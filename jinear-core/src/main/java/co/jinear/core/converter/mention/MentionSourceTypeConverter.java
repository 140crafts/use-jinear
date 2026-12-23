package co.jinear.core.converter.mention;

import co.jinear.core.model.enumtype.mention.MentionSourceType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class MentionSourceTypeConverter implements AttributeConverter<MentionSourceType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(MentionSourceType mentionSourceType) {
        return Optional.ofNullable(mentionSourceType).map(MentionSourceType::getValue).orElse(null);
    }

    @Override
    public MentionSourceType convertToEntityAttribute(Integer integer) {
        return Arrays.stream(MentionSourceType.values())
                .filter(mentionSourceType -> Objects.equals(mentionSourceType.getValue(), integer))
                .findFirst()
                .orElse(null);
    }
}
