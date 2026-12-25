package co.jinear.core.converter.workspace;

import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Mapper(componentModel = "spring")
public abstract class WorkspaceActivityFilterRequestConverter {

    @Autowired
    protected ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    @Mapping(target = "projectMemberMap", expression = "java(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships))")
    public abstract WorkspaceActivityFilterVo convert(WorkspaceActivityFilterRequest workspaceActivityFilterRequest, List<ProjectMemberDto> memberships);

}
