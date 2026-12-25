package co.jinear.core.converter.project;

import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProjectWorkflowStatusConverter {

    ProjectWorkflowStatusDto map(ProjectWorkflowStatus projectWorkflowStatus);

    ProjectWorkflowStatus map(InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo);
}
