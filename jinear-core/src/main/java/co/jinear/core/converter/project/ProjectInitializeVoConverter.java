package co.jinear.core.converter.project;

import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProjectInitializeVoConverter {

    ProjectInitializeVo map(TeamInitializeRequest teamInitializeRequest, String currentAccountId);

    @AfterMapping
    default void afterMap(@MappingTarget ProjectInitializeVo projectInitializeVo, String currentAccountId) {
        projectInitializeVo.setInitializedBy(currentAccountId);
    }
}
