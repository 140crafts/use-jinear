package co.jinear.core.converter.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TeamMembershipTeamVisibilityTypeMapConverterTest extends BaseTest {

    private final TeamMembershipTeamVisibilityTypeMapConverter converter = new TeamMembershipTeamVisibilityTypeMapConverter();

    @Test
    void should_group_memberships_by_task_visibility_of_their_team() {
        TeamMemberDto visibleOne = buildMembership("membership-visible-1", TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TeamMemberDto restricted = buildMembership("membership-restricted", TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto visibleTwo = buildMembership("membership-visible-2", TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        List<TeamMemberDto> memberships = List.of(visibleOne, restricted, visibleTwo);

        Map<TeamTaskVisibilityType, List<TeamMemberDto>> result = converter.convert(memberships);

        assertThat(result).hasSize(2);
        assertThat(result.get(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS)).containsExactly(visibleOne, visibleTwo);
        assertThat(result.get(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS)).containsExactly(restricted);
    }

    @Test
    void should_return_empty_map_when_there_is_no_membership() {
        List<TeamMemberDto> memberships = List.of();

        Map<TeamTaskVisibilityType, List<TeamMemberDto>> result = converter.convert(memberships);

        assertThat(result).isEmpty();
    }

    private TeamMemberDto buildMembership(String teamMemberId, TeamTaskVisibilityType taskVisibility) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTaskVisibility(taskVisibility);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamMemberId(teamMemberId);
        teamMemberDto.setTeam(teamDto);
        return teamMemberDto;
    }
}
