package co.jinear.core.converter.workspace;

import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.Optional;

@Converter
public class ProjectMemberRoleTypeConverter implements AttributeConverter<ProjectMemberRoleType, Integer> {

    @Override
    public Integer convertToDatabaseColumn(ProjectMemberRoleType type) {
        return Optional.ofNullable(type).map(ProjectMemberRoleType::getValue).orElse(null);
    }

    @Override
    public ProjectMemberRoleType convertToEntityAttribute(Integer integer) {
        return Arrays.stream(ProjectMemberRoleType.values())
                .filter(type -> type.getValue() == integer)
                .findFirst()
                .orElse(null);
    }
}
