package co.jinear.core.converter.vcs;

import co.jinear.core.model.enumtype.vcs.VcsProvider;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

@Converter
public class VcsProviderConverter implements AttributeConverter<VcsProvider, Integer> {

    @Override
    public Integer convertToDatabaseColumn(VcsProvider type) {
        return Optional.ofNullable(type).map(VcsProvider::getValue).orElse(null);
    }

    @Override
    public VcsProvider convertToEntityAttribute(Integer value) {
        return Arrays.stream(VcsProvider.values())
                .filter(type -> Objects.equals(type.getValue(), value))
                .findFirst()
                .orElse(null);
    }
}
