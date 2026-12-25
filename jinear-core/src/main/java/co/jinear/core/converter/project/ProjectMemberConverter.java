package co.jinear.core.converter.project;

import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = {ProjectDtoConverter.class})
public interface ProjectMemberConverter {

    @Mapping(source = "account.username.username",target = "account.username")
    @Mapping(target = "account.accountFlags", ignore = true)
    TeamMemberDto map(ProjectMember projectMember);

    ProjectMember map(ProjectMemberAddVo projectMemberAddVo);

    ProjectMemberAddVo map(AddTeamMemberRequest addTeamMemberRequest);
}
