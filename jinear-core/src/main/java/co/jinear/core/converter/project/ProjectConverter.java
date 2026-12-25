package co.jinear.core.converter.project;

import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProjectConverter {

    Project map(ProjectInitializeVo projectInitializeVo);
}
