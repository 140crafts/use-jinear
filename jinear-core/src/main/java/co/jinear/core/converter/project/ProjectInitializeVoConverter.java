package co.jinear.core.converter.project;

import co.jinear.core.model.request.project.ProjectInitializeRequest;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProjectInitializeVoConverter {

    ProjectInitializeVo map(ProjectInitializeRequest projectInitializeRequest, String currentAccountId);

    @AfterMapping
    default void afterMap(@MappingTarget ProjectInitializeVo projectInitializeVo, String currentAccountId) {
        projectInitializeVo.setInitializedBy(currentAccountId);
    }
}
