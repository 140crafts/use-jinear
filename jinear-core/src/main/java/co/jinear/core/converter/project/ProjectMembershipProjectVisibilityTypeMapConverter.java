package co.jinear.core.converter.project;

import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import org.mapstruct.Mapper;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mapper
@Component
public class ProjectMembershipProjectVisibilityTypeMapConverter {

    @Named("membershipsToVisibilityTypeMap")
    public Map<ProjectTaskVisibilityType, List<TeamMemberDto>> convert(List<TeamMemberDto> memberships) {
        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = new HashMap<>();
        memberships.forEach(teamMemberDto -> {
            TeamDto teamDto = teamMemberDto.getTeam();
            ProjectTaskVisibilityType taskVisibility = teamDto.getTaskVisibility();
            List<TeamMemberDto> teamMembershipList = teamMemberMap.getOrDefault(taskVisibility, new ArrayList<>());
            teamMembershipList.add(teamMemberDto);
            teamMemberMap.put(taskVisibility, teamMembershipList);
        });
        return teamMemberMap;
    }
}
