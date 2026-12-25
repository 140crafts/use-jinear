package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.model.vo.task.TaskFtsSearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskSearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskSearchManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String QUERY = "release";
    private static final String OPEN_TEAM_ID = "team-open";
    private static final String HIDDEN_TEAM_ID = "team-hidden";
    private static final String ADMIN_OF_HIDDEN_TEAM_ID = "team-hidden-admin";

    @Mock
    private TaskSearchService taskSearchService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    private TaskSearchManager taskSearchManager;

    @BeforeEach
    void setUp() {
        taskSearchManager = new TaskSearchManager(
                taskSearchService,
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                taskProjectVisibilityMaskService
        );
    }

    @Test
    void should_search_tasks_with_hidden_relations_masked_and_keep_page_info() {
        TaskSearchRequest request = buildRequest();
        List<TeamMemberDto> memberships = List.of(buildMembership(HIDDEN_TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.MEMBER));
        List<TaskDto> foundTasks = List.of(new TaskDto());
        List<TaskDto> tasksWithHiddenRelationsMasked = List.of(new TaskDto());
        Page<TaskDto> taskDtoPage = new PageImpl<>(foundTasks, PageRequest.of(1, 1), 3);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskSearchService.search(any(TaskFtsSearchVo.class))).thenReturn(taskDtoPage);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, foundTasks)).thenReturn(tasksWithHiddenRelationsMasked);

        TaskSearchResponse response = taskSearchManager.searchTask(request, 1);

        assertThat(response.getResult().getContent()).isEqualTo(tasksWithHiddenRelationsMasked);
        assertThat(response.getResult().getNumber()).isEqualTo(1);
        assertThat(response.getResult().getTotalElements()).isEqualTo(3);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, projectMemberRetrieveService, taskSearchService, taskProjectVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(taskSearchService).search(any(TaskFtsSearchVo.class));
        inOrder.verify(taskProjectVisibilityMaskService).maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, foundTasks);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_search_open_teams_and_admin_teams_fully_and_hidden_teams_by_owner_or_assignee() {
        TaskSearchRequest request = buildRequest();
        List<TeamMemberDto> memberships = List.of(
                buildMembership(OPEN_TEAM_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.GUEST),
                buildMembership(HIDDEN_TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.MEMBER),
                buildMembership(ADMIN_OF_HIDDEN_TEAM_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.ADMIN));
        Page<TaskDto> taskDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskSearchService.search(any(TaskFtsSearchVo.class))).thenReturn(taskDtoPage);

        taskSearchManager.searchTask(request, 2);

        ArgumentCaptor<TaskFtsSearchVo> taskFtsSearchVoCaptor = ArgumentCaptor.forClass(TaskFtsSearchVo.class);
        verify(taskSearchService).search(taskFtsSearchVoCaptor.capture());
        TaskFtsSearchVo taskFtsSearchVo = taskFtsSearchVoCaptor.getValue();
        assertThat(taskFtsSearchVo.getQuery()).isEqualTo(QUERY);
        assertThat(taskFtsSearchVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskFtsSearchVo.getVisibleToAllTeamIds()).containsExactly(OPEN_TEAM_ID, ADMIN_OF_HIDDEN_TEAM_ID);
        assertThat(taskFtsSearchVo.getOwnerOrAssigneeTeamIds()).containsExactly(HIDDEN_TEAM_ID);
        assertThat(taskFtsSearchVo.getAssignedTo()).isEqualTo(ACCOUNT_ID);
        assertThat(taskFtsSearchVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskFtsSearchVo.getPage()).isEqualTo(2);
    }

    @Test
    void should_search_only_memberships_of_requested_teams() {
        TaskSearchRequest request = buildRequest();
        request.setTeamIdList(List.of(OPEN_TEAM_ID));
        List<TeamMemberDto> memberships = List.of(buildMembership(OPEN_TEAM_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        Page<TaskDto> taskDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(OPEN_TEAM_ID))).thenReturn(memberships);
        when(taskSearchService.search(any(TaskFtsSearchVo.class))).thenReturn(taskDtoPage);

        taskSearchManager.searchTask(request, 0);

        ArgumentCaptor<TaskFtsSearchVo> taskFtsSearchVoCaptor = ArgumentCaptor.forClass(TaskFtsSearchVo.class);
        verify(taskSearchService).search(taskFtsSearchVoCaptor.capture());
        assertThat(taskFtsSearchVoCaptor.getValue().getVisibleToAllTeamIds()).containsExactly(OPEN_TEAM_ID);
        assertThat(taskFtsSearchVoCaptor.getValue().getOwnerOrAssigneeTeamIds()).isEmpty();
    }

    @Test
    void should_refuse_search_when_account_is_not_in_workspace() {
        TaskSearchRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskSearchManager.searchTask(request, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberRetrieveService, taskSearchService, taskProjectVisibilityMaskService);
    }

    @Test
    void should_refuse_search_when_team_list_has_a_blank_element() {
        TaskSearchRequest request = buildRequest();
        request.setTeamIdList(Arrays.asList(OPEN_TEAM_ID, ""));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskSearchManager.searchTask(request, 0))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(projectMemberRetrieveService, taskSearchService);
    }

    private TaskSearchRequest buildRequest() {
        TaskSearchRequest request = new TaskSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setQuery(QUERY);
        return request;
    }

    private TeamMemberDto buildMembership(String teamId, ProjectTaskVisibilityType taskVisibility, ProjectMemberRoleType role) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(teamId);
        teamDto.setTaskVisibility(taskVisibility);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamId(teamId);
        teamMemberDto.setTeam(teamDto);
        teamMemberDto.setRole(role);
        return teamMemberDto;
    }
}
