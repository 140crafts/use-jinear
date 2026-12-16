package co.jinear.core.converter.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.enumtype.team.TeamJoinMethodType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.enumtype.team.TeamVisibilityType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TeamDtoConverterTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "Engineering";
    private static final String USERNAME = "engineering";
    private static final String TAG = "eng";
    private static final String STATUS_ID = "status-1";
    private static final String STATUS_NAME = "Backlog";
    private static final int STATUS_ORDER = 7;

    private final TeamDtoConverter converter = Mappers.getMapper(TeamDtoConverter.class);

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        TeamWorkflowStatus status = new TeamWorkflowStatus();
        status.setTeamWorkflowStatusId(STATUS_ID);
        status.setTeamId(TEAM_ID);
        status.setWorkspaceId(WORKSPACE_ID);
        status.setWorkflowStateGroup(TeamWorkflowStateGroup.BACKLOG);
        status.setName(STATUS_NAME);
        status.setOrder(STATUS_ORDER);
        Team team = new Team();
        team.setTeamId(TEAM_ID);
        team.setWorkspaceId(WORKSPACE_ID);
        team.setName(NAME);
        team.setUsername(USERNAME);
        team.setTag(TAG);
        team.setVisibility(TeamVisibilityType.HIDDEN);
        team.setJoinMethod(TeamJoinMethodType.ON_DEMAND);
        team.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        team.setTeamState(TeamStateType.ARCHIVED);
        team.setCreatedDate(createdDate);
        team.setWorkflowStatuses(Set.of(status));

        TeamDto result = converter.map(team);

        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTag()).isEqualTo(TAG);
        assertThat(result.getVisibility()).isEqualTo(TeamVisibilityType.HIDDEN);
        assertThat(result.getJoinMethod()).isEqualTo(TeamJoinMethodType.ON_DEMAND);
        assertThat(result.getTaskVisibility()).isEqualTo(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        assertThat(result.getTeamState()).isEqualTo(TeamStateType.ARCHIVED);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getWorkflowStatuses()).hasSize(1);
        TeamWorkflowStatusDto statusDto = result.getWorkflowStatuses().iterator().next();
        assertThat(statusDto.getTeamWorkflowStatusId()).isEqualTo(STATUS_ID);
        assertThat(statusDto.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(statusDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(statusDto.getWorkflowStateGroup()).isEqualTo(TeamWorkflowStateGroup.BACKLOG);
        assertThat(statusDto.getName()).isEqualTo(STATUS_NAME);
        assertThat(statusDto.getOrder()).isEqualTo(STATUS_ORDER);
    }

    @Test
    void should_map_team_without_workflow_statuses() {
        Team team = new Team();
        team.setTeamId(TEAM_ID);

        TeamDto result = converter.map(team);

        assertThat(result.getWorkflowStatuses()).isNull();
    }

    @Test
    void should_map_to_null_when_team_is_null() {
        TeamDto result = converter.map(null);

        assertThat(result).isNull();
    }
}
