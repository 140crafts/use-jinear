package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AsyncProjectActivityServiceTest extends BaseTest {

    private static final String INITIALIZED_BY = "account-admin";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;

    private AsyncProjectActivityService asyncProjectActivityService;

    @BeforeEach
    void setUp() {
        asyncProjectActivityService = new AsyncProjectActivityService(workspaceActivityService);
    }

    @Test
    void should_create_member_join_activity_for_each_added_member() {
        TeamMemberDto firstMember = buildMember("account-1");
        TeamMemberDto secondMember = buildMember("account-2");

        asyncProjectActivityService.initializeProjectMemberAddedBatchActivity(INITIALIZED_BY, List.of(firstMember, secondMember));

        ArgumentCaptor<WorkspaceActivityCreateVo> activityCaptor = ArgumentCaptor.forClass(WorkspaceActivityCreateVo.class);
        verify(workspaceActivityService, times(2)).createWorkspaceActivity(activityCaptor.capture());
        List<WorkspaceActivityCreateVo> activities = activityCaptor.getAllValues();
        assertThat(activities).extracting(WorkspaceActivityCreateVo::getRelatedObjectId).containsExactly("account-1", "account-2");
        WorkspaceActivityCreateVo firstActivity = activities.getFirst();
        assertThat(firstActivity.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(firstActivity.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(firstActivity.getPerformedBy()).isEqualTo(INITIALIZED_BY);
        assertThat(firstActivity.getType()).isEqualTo(WorkspaceActivityType.MEMBER_JOIN);
        assertThat(firstActivity.getTaskId()).isNull();
        assertThat(firstActivity.getBoardId()).isNull();
        assertThat(firstActivity.getOldState()).isNull();
        assertThat(firstActivity.getNewState()).isNull();
    }

    @Test
    void should_create_no_activity_for_empty_member_list() {
        asyncProjectActivityService.initializeProjectMemberAddedBatchActivity(INITIALIZED_BY, List.of());

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_do_nothing_for_single_member_activity_placeholder() {
        asyncProjectActivityService.initializeProjectMemberAddedActivity();

        verifyNoInteractions(workspaceActivityService);
    }

    private TeamMemberDto buildMember(String accountId) {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setAccountId(accountId);
        teamMemberDto.setWorkspaceId(WORKSPACE_ID);
        teamMemberDto.setTeamId(TEAM_ID);
        return teamMemberDto;
    }
}
