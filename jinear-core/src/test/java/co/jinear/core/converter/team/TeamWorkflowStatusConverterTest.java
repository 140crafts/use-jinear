package co.jinear.core.converter.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.team.TeamWorkflowStatus;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.team.workflow.InitializeTeamWorkflowStatusVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TeamWorkflowStatusConverterTest extends BaseTest {

    private static final String STATUS_ID = "status-1";
    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "In review";
    private static final int ORDER = 4;
    private static final String ICON_COLOR = "2863d9";

    private final TeamWorkflowStatusConverter converter = Mappers.getMapper(TeamWorkflowStatusConverter.class);

    @Test
    void should_map_entity_to_dto() {
        TeamWorkflowStatus teamWorkflowStatus = new TeamWorkflowStatus();
        teamWorkflowStatus.setTeamWorkflowStatusId(STATUS_ID);
        teamWorkflowStatus.setTeamId(TEAM_ID);
        teamWorkflowStatus.setWorkspaceId(WORKSPACE_ID);
        teamWorkflowStatus.setWorkflowStateGroup(TeamWorkflowStateGroup.STARTED);
        teamWorkflowStatus.setName(NAME);
        teamWorkflowStatus.setOrder(ORDER);
        teamWorkflowStatus.setIcon(AppIconEnumType.ROCKET);
        teamWorkflowStatus.setIconColor(ICON_COLOR);

        TeamWorkflowStatusDto result = converter.map(teamWorkflowStatus);

        assertThat(result.getTeamWorkflowStatusId()).isEqualTo(STATUS_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getWorkflowStateGroup()).isEqualTo(TeamWorkflowStateGroup.STARTED);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getOrder()).isEqualTo(ORDER);
        assertThat(result.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(result.getIconColor()).isEqualTo(ICON_COLOR);
    }

    @Test
    void should_map_null_entity_to_null_dto() {
        TeamWorkflowStatus teamWorkflowStatus = null;

        TeamWorkflowStatusDto result = converter.map(teamWorkflowStatus);

        assertThat(result).isNull();
    }

    @Test
    void should_map_initialize_vo_to_entity() {
        InitializeTeamWorkflowStatusVo vo = new InitializeTeamWorkflowStatusVo(TEAM_ID, WORKSPACE_ID, TeamWorkflowStateGroup.COMPLETED, NAME);

        TeamWorkflowStatus result = converter.map(vo);

        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getWorkflowStateGroup()).isEqualTo(TeamWorkflowStateGroup.COMPLETED);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getTeamWorkflowStatusId()).isNull();
        assertThat(result.getOrder()).isNull();
        assertThat(result.getIcon()).isNull();
        assertThat(result.getIconColor()).isNull();
    }

    @Test
    void should_map_null_initialize_vo_to_null_entity() {
        InitializeTeamWorkflowStatusVo vo = null;

        TeamWorkflowStatus result = converter.map(vo);

        assertThat(result).isNull();
    }
}
