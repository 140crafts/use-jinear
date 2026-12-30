package co.jinear.core.converter.vcs;

import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class VcsTokenWriteAccessConverter implements AttributeConverter<VcsTokenWriteAccess, Integer> {

    @Override
    public Integer convertToDatabaseColumn(VcsTokenWriteAccess type) {
        return Optional.ofNullable(type).map(VcsTokenWriteAccess::getValue).orElse(null);
    }

    @Override
    public VcsTokenWriteAccess convertToEntityAttribute(Integer value) {
        return Arrays.stream(VcsTokenWriteAccess.values())
                .filter(type -> Objects.equals(type.getValue(), value))
                .findFirst()
                .orElse(null);
    }
}
