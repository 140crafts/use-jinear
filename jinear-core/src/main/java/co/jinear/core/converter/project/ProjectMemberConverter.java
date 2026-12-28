package co.jinear.core.converter.project;

import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.request.project.AddProjectMemberRequest;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = {ProjectDtoConverter.class})
public interface ProjectMemberConverter {

    @Mapping(source = "account.username.username",target = "account.username")
    @Mapping(target = "account.accountFlags", ignore = true)
    ProjectMemberDto map(ProjectMember projectMember);

    @Mapping(source = "account.username.username",target = "account.username")
    @Mapping(target = "account.accountFlags", ignore = true)
    CurrentAccountProjectMembershipDto mapToCurrentAccountProjectMembershipDto(ProjectMember projectMember);

    ProjectMember map(ProjectMemberAddVo projectMemberAddVo);

    ProjectMemberAddVo map(AddProjectMemberRequest addProjectMemberRequest);
}
