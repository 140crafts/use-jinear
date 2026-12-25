package co.jinear.core.converter.project;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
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
    public Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> convert(List<ProjectMemberDto> memberships) {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = new HashMap<>();
        memberships.forEach(projectMemberDto -> {
            ProjectDto projectDto = projectMemberDto.getProject();
            ProjectTaskVisibilityType taskVisibility = projectDto.getTaskVisibility();
            List<ProjectMemberDto> projectMembershipList = projectMemberMap.getOrDefault(taskVisibility, new ArrayList<>());
            projectMembershipList.add(projectMemberDto);
            projectMemberMap.put(taskVisibility, projectMembershipList);
        });
        return projectMemberMap;
    }
}
