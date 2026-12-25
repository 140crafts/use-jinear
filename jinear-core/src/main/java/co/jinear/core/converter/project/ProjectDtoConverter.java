package co.jinear.core.converter.project;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.entity.project.Project;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProjectDtoConverter {

    ProjectDto map(Project project);
}
