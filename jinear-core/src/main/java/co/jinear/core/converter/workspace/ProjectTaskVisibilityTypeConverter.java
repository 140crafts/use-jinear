package co.jinear.core.converter.workspace;

import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Optional;

@Converter
public class ProjectTaskVisibilityTypeConverter implements AttributeConverter<ProjectTaskVisibilityType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(ProjectTaskVisibilityType type) {
        return Optional.ofNullable(type).map(ProjectTaskVisibilityType::getValue).orElse(null);
    }

    @Override
    public ProjectTaskVisibilityType convertToEntityAttribute(Integer integer) {
        return Arrays.stream(ProjectTaskVisibilityType.values())
                .filter(type -> type.getValue() == integer)
                .findFirst()
                .orElse(null);
    }
}
