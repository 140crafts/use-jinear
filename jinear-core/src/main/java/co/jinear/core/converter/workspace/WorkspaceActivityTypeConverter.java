package co.jinear.core.converter.workspace;

import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Optional;

@Converter
public class WorkspaceActivityTypeConverter implements AttributeConverter<WorkspaceActivityType, String> {

    @Override
    public String convertToDatabaseColumn(WorkspaceActivityType type) {
        return Optional.ofNullable(type).map(WorkspaceActivityType::name).orElse(null);
    }

    @Override
    public WorkspaceActivityType convertToEntityAttribute(String name) {
        return Arrays.stream(WorkspaceActivityType.values())
                .filter(type -> type.name().equals(name))
                .findFirst()
                .orElse(null);
    }
}
