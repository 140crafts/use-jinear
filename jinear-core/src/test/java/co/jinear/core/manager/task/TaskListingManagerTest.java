package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskFilterRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.project.MilestoneDto;
import co.jinear.core.model.dto.project.ProjectTeamDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.FilterSort;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String OTHER_TEAM_ID = "team-2";
    private static final String PROJECT_ID = "project-1";
    private static final String MILESTONE_ID = "milestone-1";
    private static final String BOARD_ID = "board-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TaskListingService taskListingService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TaskFilterRequestConverter taskFilterRequestConverter;
    @Mock
    private ProjectTeamListingService projectTeamListingService;
    @Mock
    private MilestoneRetrieveService milestoneRetrieveService;
    @Mock
    private TaskTeamVisibilityMaskService taskTeamVisibilityMaskService;

    private TaskListingManager taskListingManager;

    @BeforeEach
    void setUp() {
        taskListingManager = new TaskListingManager(
                sessionInfoService,
                workspaceValidator,
                taskListingService,
                teamMemberRetrieveService,
                taskFilterRequestConverter,
                projectTeamListingService,
                milestoneRetrieveService,
                taskTeamVisibilityMaskService
        );
    }

    @Test
    void should_filter_tasks_of_memberships_in_active_teams_with_hidden_relations_masked_and_keep_page_info() {
        TaskFilterRequest request = buildRequest();
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, TeamMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        List<TaskDto> listedTasks = List.of(new TaskDto());
        List<TaskDto> tasksWithHiddenRelationsMasked = List.of(new TaskDto());
        Page<TaskDto> taskDtoPage = new PageImpl<>(listedTasks, PageRequest.of(2, 1), 7);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskFilterRequestConverter.convert(request, memberships)).thenReturn(taskSearchFilterVo);
        when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(taskDtoPage);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, listedTasks)).thenReturn(tasksWithHiddenRelationsMasked);

        TaskListingPaginatedResponse response = taskListingManager.filterTasks(request);

        assertThat(response.getTaskDtoPage().getContent()).isEqualTo(tasksWithHiddenRelationsMasked);
        assertThat(response.getTaskDtoPage().getNumber()).isEqualTo(2);
        assertThat(response.getTaskDtoPage().getTotalElements()).isEqualTo(7);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, teamMemberRetrieveService, taskFilterRequestConverter, taskListingService,
                taskTeamVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(teamMemberRetrieveService).retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(taskFilterRequestConverter).convert(request, memberships);
        inOrder.verify(taskListingService).filterTasks(taskSearchFilterVo);
        inOrder.verify(taskTeamVisibilityMaskService).maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, listedTasks);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(projectTeamListingService, milestoneRetrieveService);
    }

    @Test
    void should_filter_tasks_with_memberships_of_requested_teams_only() {
        TaskFilterRequest request = buildRequest();
        request.setTeamIdList(List.of(TEAM_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(teamMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(TEAM_ID))).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
        verify(teamMemberRetrieveService).retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(TEAM_ID));
    }

    @Test
    void should_filter_tasks_with_memberships_in_active_teams_when_team_list_is_empty() {
        TaskFilterRequest request = buildRequest();
        request.setTeamIdList(List.of());
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_refuse_board_order_sort_when_no_board_is_given() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NotValidException.class)
                .hasMessage("task.filter.task-board-order-single-board");

        verifyNoInteractions(workspaceValidator, teamMemberRetrieveService, taskListingService);
    }

    @Test
    void should_refuse_board_order_sort_when_two_boards_are_given() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);
        request.setTaskboardIds(List.of(BOARD_ID, "board-2"));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NotValidException.class)
                .hasMessage("task.filter.task-board-order-single-board");

        verifyNoInteractions(workspaceValidator, teamMemberRetrieveService, taskListingService);
    }

    @Test
    void should_filter_tasks_in_board_order_when_exactly_one_board_is_given() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);
        request.setTaskboardIds(List.of(BOARD_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_refuse_filter_when_team_list_has_a_blank_element() {
        TaskFilterRequest request = buildRequest();
        request.setTeamIdList(Arrays.asList(TEAM_ID, " "));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(workspaceValidator, teamMemberRetrieveService, taskListingService);
    }

    @Test
    void should_refuse_filter_when_account_is_not_in_workspace() {
        TaskFilterRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(teamMemberRetrieveService, taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_refuse_filter_when_account_is_not_member_of_every_requested_team() {
        TaskFilterRequest request = buildRequest();
        request.setTeamIdList(List.of(TEAM_ID, OTHER_TEAM_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(TEAM_ID, OTHER_TEAM_ID))).thenReturn(memberships);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_refuse_filter_when_a_membership_is_not_of_the_requested_team() {
        TaskFilterRequest request = buildRequest();
        request.setTeamIdList(List.of(OTHER_TEAM_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(OTHER_TEAM_ID))).thenReturn(memberships);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_refuse_filter_when_guest_is_in_team_that_shows_tasks_only_to_owner_assignee_and_admins() {
        TaskFilterRequest request = buildRequest();
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, TeamMemberRoleType.GUEST));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_filter_tasks_for_guest_in_team_that_shows_tasks_to_all_members() {
        TaskFilterRequest request = buildRequest();
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.GUEST));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_refuse_project_filter_when_project_is_not_in_any_team_of_account() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIds(List.of(PROJECT_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(projectTeamListingService.retrieveAllByTeamId(List.of(TEAM_ID))).thenReturn(List.of());

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_filter_tasks_by_milestone_of_a_project_of_account_team() {
        TaskFilterRequest request = buildRequest();
        request.setMilestoneIds(List.of(MILESTONE_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        ProjectTeamDto projectTeamDto = buildProjectTeamDto();
        MilestoneDto milestoneDto = buildMilestoneDto(MILESTONE_ID);
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(projectTeamListingService.retrieveAllByTeamId(List.of(TEAM_ID))).thenReturn(List.of(projectTeamDto));
        when(milestoneRetrieveService.retrieveAllByProjectIds(List.of(PROJECT_ID))).thenReturn(List.of(milestoneDto));

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_refuse_milestone_filter_when_milestone_is_not_in_projects_of_account_teams() {
        TaskFilterRequest request = buildRequest();
        request.setMilestoneIds(List.of(MILESTONE_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(TEAM_ID, TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, TeamMemberRoleType.MEMBER));
        ProjectTeamDto projectTeamDto = buildProjectTeamDto();
        MilestoneDto milestoneDto = buildMilestoneDto("milestone-2");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccountInActiveTeams(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(projectTeamListingService.retrieveAllByTeamId(List.of(TEAM_ID))).thenReturn(List.of(projectTeamDto));
        when(milestoneRetrieveService.retrieveAllByProjectIds(List.of(PROJECT_ID))).thenReturn(List.of(milestoneDto));

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    private void givenAccountAndListing(List<TeamMemberDto> memberships, TaskFilterRequest request, TaskSearchFilterVo taskSearchFilterVo) {
        Page<TaskDto> taskDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskFilterRequestConverter.convert(request, memberships)).thenReturn(taskSearchFilterVo);
        when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(taskDtoPage);
        when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, List.of())).thenReturn(List.of());
    }

    private TaskFilterRequest buildRequest() {
        TaskFilterRequest request = new TaskFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        return request;
    }

    private TeamMemberDto buildMembership(String teamId, TeamTaskVisibilityType taskVisibility, TeamMemberRoleType role) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(teamId);
        teamDto.setTaskVisibility(taskVisibility);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamId(teamId);
        teamMemberDto.setTeam(teamDto);
        teamMemberDto.setRole(role);
        return teamMemberDto;
    }

    private ProjectTeamDto buildProjectTeamDto() {
        ProjectTeamDto projectTeamDto = new ProjectTeamDto();
        projectTeamDto.setProjectId(PROJECT_ID);
        projectTeamDto.setTeamId(TEAM_ID);
        return projectTeamDto;
    }

    private MilestoneDto buildMilestoneDto(String milestoneId) {
        MilestoneDto milestoneDto = new MilestoneDto();
        milestoneDto.setMilestoneId(milestoneId);
        milestoneDto.setProjectId(PROJECT_ID);
        return milestoneDto;
    }
}
