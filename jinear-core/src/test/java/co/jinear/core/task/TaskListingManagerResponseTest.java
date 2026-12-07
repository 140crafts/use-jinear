package co.jinear.core.task;

import co.jinear.core.converter.task.TaskFilterRequestConverter;
import co.jinear.core.manager.task.TaskListingManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.MilestoneRetrieveService;
import co.jinear.core.service.project.ProjectTeamListingService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TaskListingManagerResponseTest {

    private static final String CALLER = "caller";

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskListingService taskListingService = Mockito.mock(TaskListingService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskFilterRequestConverter taskFilterRequestConverter = Mockito.mock(TaskFilterRequestConverter.class);
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService = Mockito.mock(TaskTeamVisibilityMaskService.class);
    private final TaskListingManager taskListingManager = new TaskListingManager(
            sessionInfoService,
            Mockito.mock(WorkspaceValidator.class),
            taskListingService,
            teamMemberRetrieveService,
            taskFilterRequestConverter,
            Mockito.mock(ProjectTeamListingService.class),
            Mockito.mock(MilestoneRetrieveService.class),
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
    void theListAnswersWithTheRelationsHiddenFromTheCallerMaskedAndKeepsThePageInfo() {
        TaskFilterRequest request = new TaskFilterRequest();
        request.setWorkspaceId("ws-1");
        List<TeamMemberDto> membershipsOfCaller = List.of(membershipOfCaller());
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        List<TaskDto> listedTasks = List.of(new TaskDto());
        List<TaskDto> tasksWithHiddenRelationsMasked = List.of(new TaskDto());
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        Mockito.when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(CALLER, "ws-1")).thenReturn(membershipsOfCaller);
        Mockito.when(taskFilterRequestConverter.convert(request, membershipsOfCaller)).thenReturn(taskSearchFilterVo);
        Mockito.when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(new PageImpl<>(listedTasks, PageRequest.of(2, 1), 7));
        Mockito.when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(CALLER, membershipsOfCaller, listedTasks)).thenReturn(tasksWithHiddenRelationsMasked);

        TaskListingPaginatedResponse response = taskListingManager.filterTasks(request);

        assertThat(response.getTaskDtoPage().getContent()).isEqualTo(tasksWithHiddenRelationsMasked);
        assertThat(response.getTaskDtoPage().getNumber()).isEqualTo(2);
        assertThat(response.getTaskDtoPage().getTotalElements()).isEqualTo(7);
    }
}
