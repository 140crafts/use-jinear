package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectMembershipProjectVisibilityTypeMapConverterTest extends BaseTest {

    private final ProjectMembershipProjectVisibilityTypeMapConverter converter = new ProjectMembershipProjectVisibilityTypeMapConverter();

    @Test
    void should_group_memberships_by_task_visibility_of_their_team() {
        TeamMemberDto visibleOne = buildMembership("membership-visible-1", ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TeamMemberDto restricted = buildMembership("membership-restricted", ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto visibleTwo = buildMembership("membership-visible-2", ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        List<TeamMemberDto> memberships = List.of(visibleOne, restricted, visibleTwo);

        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> result = converter.convert(memberships);

        assertThat(result).hasSize(2);
        assertThat(result.get(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)).containsExactly(visibleOne, visibleTwo);
        assertThat(result.get(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)).containsExactly(restricted);
    }

    @Test
    void should_return_empty_map_when_there_is_no_membership() {
        List<TeamMemberDto> memberships = List.of();

        Map<ProjectTaskVisibilityType, List<TeamMemberDto>> result = converter.convert(memberships);

        assertThat(result).isEmpty();
    }

    private TeamMemberDto buildMembership(String teamMemberId, ProjectTaskVisibilityType taskVisibility) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTaskVisibility(taskVisibility);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamMemberId(teamMemberId);
        teamMemberDto.setTeam(teamDto);
        return teamMemberDto;
    }
}
