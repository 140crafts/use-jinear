package co.jinear.core.converter.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.enumtype.team.TeamJoinMethodType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.enumtype.team.TeamVisibilityType;
import co.jinear.core.model.vo.team.TeamInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TeamConverterTest extends BaseTest {

    private static final String INITIALIZED_BY = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "Engineering";
    private static final String USERNAME = "engineering";
    private static final String TAG = "eng";

    private final TeamConverter converter = Mappers.getMapper(TeamConverter.class);

    @Test
    void should_map() {
        TeamInitializeVo teamInitializeVo = new TeamInitializeVo();
        teamInitializeVo.setInitializedBy(INITIALIZED_BY);
        teamInitializeVo.setWorkspaceId(WORKSPACE_ID);
        teamInitializeVo.setName(NAME);
        teamInitializeVo.setUsername(USERNAME);
        teamInitializeVo.setTag(TAG);
        teamInitializeVo.setVisibility(TeamVisibilityType.HIDDEN);
        teamInitializeVo.setJoinMethod(TeamJoinMethodType.ON_DEMAND);
        teamInitializeVo.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        teamInitializeVo.setTeamState(TeamStateType.ARCHIVED);

        Team result = converter.map(teamInitializeVo);

        assertThat(result.getInitializedBy()).isEqualTo(INITIALIZED_BY);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTag()).isEqualTo(TAG);
        assertThat(result.getVisibility()).isEqualTo(TeamVisibilityType.HIDDEN);
        assertThat(result.getJoinMethod()).isEqualTo(TeamJoinMethodType.ON_DEMAND);
        assertThat(result.getTaskVisibility()).isEqualTo(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        assertThat(result.getTeamState()).isEqualTo(TeamStateType.ARCHIVED);
        assertThat(result.getTeamId()).isNull();
    }

    @Test
    void should_map_team_state_active_by_default() {
        TeamInitializeVo teamInitializeVo = new TeamInitializeVo();

        Team result = converter.map(teamInitializeVo);

        assertThat(result.getTeamState()).isEqualTo(TeamStateType.ACTIVE);
    }

    @Test
    void should_map_to_null_when_vo_is_null() {
        Team result = converter.map(null);

        assertThat(result).isNull();
    }
}
