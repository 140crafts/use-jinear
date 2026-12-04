package co.jinear.core.task;

import co.jinear.core.manager.task.TaskSearchManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.model.vo.task.TaskFtsSearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskSearchService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TaskSearchManagerResponseTest {

    private static final String CALLER = "caller";

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskSearchService taskSearchService = Mockito.mock(TaskSearchService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService = Mockito.mock(TaskTeamVisibilityMaskService.class);
    private final TaskSearchManager taskSearchManager = new TaskSearchManager(
            taskSearchService,
            sessionInfoService,
            Mockito.mock(WorkspaceValidator.class),
            teamMemberRetrieveService,
            taskTeamVisibilityMaskService);

    private TeamMemberDto membershipOfCaller() {
        TeamDto team = new TeamDto();
        team.setTeamId("team-1");
        team.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TeamMemberDto membership = new TeamMemberDto();
        membership.setTeamId("team-1");
        membership.setTeam(team);
        membership.setRole(TeamMemberRoleType.MEMBER);
        return membership;
    }

    @Test
    void theSearchAnswersWithTheRelationsHiddenFromTheCallerMaskedAndKeepsThePageInfo() {
        TaskSearchRequest request = new TaskSearchRequest();
        request.setWorkspaceId("ws-1");
        request.setQuery("query");
        List<TeamMemberDto> membershipsOfCaller = List.of(membershipOfCaller());
        List<TaskDto> foundTasks = List.of(new TaskDto());
        List<TaskDto> tasksWithHiddenRelationsMasked = List.of(new TaskDto());
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        Mockito.when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(CALLER, "ws-1")).thenReturn(membershipsOfCaller);
        Mockito.when(taskSearchService.search(Mockito.any(TaskFtsSearchVo.class))).thenReturn(new PageImpl<>(foundTasks, PageRequest.of(1, 1), 3));
        Mockito.when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(CALLER, membershipsOfCaller, foundTasks)).thenReturn(tasksWithHiddenRelationsMasked);

        TaskSearchResponse response = taskSearchManager.searchTask(request, 1);

        assertThat(response.getResult().getContent()).isEqualTo(tasksWithHiddenRelationsMasked);
        assertThat(response.getResult().getNumber()).isEqualTo(1);
        assertThat(response.getResult().getTotalElements()).isEqualTo(3);
    }
}
