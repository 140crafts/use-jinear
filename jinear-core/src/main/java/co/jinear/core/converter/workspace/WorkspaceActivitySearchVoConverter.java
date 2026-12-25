package co.jinear.core.converter.workspace;

import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface WorkspaceActivitySearchVoConverter {

    @Mapping(target = "createdDateAfter", ignore = true)
    WorkspaceActivitySearchVo convert(String workspaceId,
                                      String accountIdPerspective,
                                      boolean accountWorkspaceAdminOrOwner,
                                      List<TeamMemberDto> teamMembershipsOfAccount,
                                      String performedBySessionIdToLeaveOut);
}
