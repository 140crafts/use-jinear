package co.jinear.core.manager.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamJoinMethodType;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamMembershipsResponse;
import co.jinear.core.model.vo.team.member.TeamMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberActivityService;
import co.jinear.core.service.team.member.TeamMemberListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.team.member.TeamMemberService;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamMemberManagerTest extends BaseTest {

    private static final String CALLER = "caller";
    private static final String SESSION_ID = "session-1";
    private static final String NEW_MEMBER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "ws-1";
    private static final String TEAM_ID = "team-1";
    private static final String SECOND_TEAM_ID = "team-2";
    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final List<WorkspaceAccountRoleType> WORKSPACE_ADMIN_ROLES = List.of(WorkspaceAccountRoleType.ADMIN, WorkspaceAccountRoleType.OWNER);

    @Mock
    private TeamMemberListingService teamMemberListingService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TeamAccessValidator teamAccessValidator;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private TeamMemberService teamMemberService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TeamMemberConverter teamMemberConverter;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private PassiveService passiveService;
    @Mock
    private TeamMemberActivityService teamMemberActivityService;

    private TeamMemberManager teamMemberManager;

    @BeforeEach
    void setUp() {
        teamMemberManager = new TeamMemberManager(
                teamMemberListingService,
                sessionInfoService,
                teamAccessValidator,
                teamRetrieveService,
                teamMemberService,
                teamMemberRetrieveService,
                teamMemberConverter,
                workspaceValidator,
                passiveService,
                teamMemberActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
    }

    @Test
    void should_add_team_member_to_active_team_after_admin_check_and_initialize_activity() {
        AddTeamMemberRequest request = buildAddRequest();
        TeamDto teamDto = buildTeam(TeamJoinMethodType.FROM_PROJECT_ADMIN);
        TeamMemberAddVo teamMemberAddVo = new TeamMemberAddVo();
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE)).thenReturn(true);
        when(teamMemberConverter.map(request)).thenReturn(teamMemberAddVo);
        when(teamMemberService.addTeamMember(teamMemberAddVo)).thenReturn(teamMemberDto);

        BaseResponse response = teamMemberManager.addTeamMember(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamRetrieveService, teamMemberService, teamMemberActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);
        inOrder.verify(teamRetrieveService).checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE);
        inOrder.verify(teamMemberService).addTeamMember(teamMemberAddVo);
        inOrder.verify(teamMemberActivityService).initializeTeamMemberAddedActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_throw_exception_when_adding_member_to_team_that_is_not_active() {
        AddTeamMemberRequest request = buildAddRequest();
        TeamDto teamDto = buildTeam(TeamJoinMethodType.FROM_PROJECT_ADMIN);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(teamRetrieveService.checkTeamExistenceWithState(WORKSPACE_ID, TEAM_ID, TeamStateType.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> teamMemberManager.addTeamMember(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamMemberConverter, teamMemberService);
    }

    @Test
    void should_throw_exception_when_adding_member_without_team_or_workspace_admin_access() {
        AddTeamMemberRequest request = buildAddRequest();
        TeamDto teamDto = buildTeam(TeamJoinMethodType.FROM_PROJECT_ADMIN);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> teamMemberManager.addTeamMember(request))
                .isInstanceOf(NoAccessException.class);

        verify(teamRetrieveService, never()).checkTeamExistenceWithState(anyString(), anyString(), any(TeamStateType.class));
        verifyNoInteractions(teamMemberService);
    }

    @Test
    void should_kick_team_member_assign_passive_ownership_and_initialize_activity() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamMemberRetrieveService.retrieve(TEAM_MEMBER_ID)).thenReturn(teamMemberDto);
        when(teamMemberService.removeTeamMember(TEAM_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = teamMemberManager.kickTeamMember(TEAM_MEMBER_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamAccessValidator, teamMemberService, passiveService, teamMemberActivityService);
        inOrder.verify(teamAccessValidator).validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);
        inOrder.verify(teamMemberService).removeTeamMember(TEAM_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, CALLER);
        inOrder.verify(teamMemberActivityService).initializeTeamMemberRemovedActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_throw_exception_when_kicking_without_team_or_workspace_admin_access() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(teamMemberRetrieveService.retrieve(TEAM_MEMBER_ID)).thenReturn(teamMemberDto);
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> teamMemberManager.kickTeamMember(TEAM_MEMBER_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamMemberService, passiveService);
    }

    @ParameterizedTest
    @EnumSource(value = TeamJoinMethodType.class, names = "FROM_PROJECT_ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void should_join_team_as_member_and_initialize_activity_when_join_method_does_not_need_team_admin(TeamJoinMethodType joinMethod) {
        TeamDto teamDto = buildTeam(joinMethod);
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(teamMemberService.addTeamMember(any(TeamMemberAddVo.class))).thenReturn(teamMemberDto);

        BaseResponse response = teamMemberManager.joinTeam(TEAM_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<TeamMemberAddVo> voCaptor = ArgumentCaptor.forClass(TeamMemberAddVo.class);
        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(workspaceValidator, never()).validateWorkspaceRoles(anyString(), anyString(), any());
        verify(teamMemberService).addTeamMember(voCaptor.capture());
        TeamMemberAddVo teamMemberAddVo = voCaptor.getValue();
        assertThat(teamMemberAddVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(teamMemberAddVo.getAccountId()).isEqualTo(CALLER);
        assertThat(teamMemberAddVo.getRole()).isEqualTo(TeamMemberRoleType.MEMBER);
        verify(teamMemberActivityService).initializeTeamMemberJoinedActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_join_team_that_needs_team_admin_when_account_is_workspace_admin_or_owner() {
        TeamDto teamDto = buildTeam(TeamJoinMethodType.FROM_PROJECT_ADMIN);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);

        teamMemberManager.joinTeam(TEAM_ID);

        InOrder inOrder = Mockito.inOrder(workspaceValidator, teamMemberService);
        inOrder.verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).validateWorkspaceRoles(CALLER, WORKSPACE_ID, WORKSPACE_ADMIN_ROLES);
        inOrder.verify(teamMemberService).addTeamMember(any(TeamMemberAddVo.class));
    }

    @Test
    void should_throw_exception_when_joining_team_that_needs_team_admin_as_workspace_member() {
        TeamDto teamDto = buildTeam(TeamJoinMethodType.FROM_PROJECT_ADMIN);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateWorkspaceRoles(CALLER, WORKSPACE_ID, WORKSPACE_ADMIN_ROLES);

        assertThatThrownBy(() -> teamMemberManager.joinTeam(TEAM_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamMemberService);
    }

    @Test
    void should_throw_exception_when_joining_team_without_workspace_access() {
        TeamDto teamDto = buildTeam(TeamJoinMethodType.ON_DEMAND);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> teamMemberManager.joinTeam(TEAM_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamMemberService);
    }

    @Test
    void should_leave_team_assign_passive_ownership_and_initialize_activity() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(teamMemberRetrieveService.retrieve(CALLER, TEAM_ID)).thenReturn(teamMemberDto);
        when(teamMemberService.removeTeamMember(TEAM_MEMBER_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = teamMemberManager.leaveTeam(TEAM_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(teamMemberService, passiveService, teamMemberActivityService);
        inOrder.verify(teamMemberService).removeTeamMember(TEAM_MEMBER_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, CALLER);
        inOrder.verify(teamMemberActivityService).initializeTeamMemberLeftActivity(CALLER, SESSION_ID, teamMemberDto);
    }

    @Test
    void should_throw_exception_when_leaving_team_the_account_is_not_member_of() {
        when(teamMemberRetrieveService.retrieve(CALLER, TEAM_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> teamMemberManager.leaveTeam(TEAM_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(teamMemberService, passiveService);
    }

    @Test
    void should_retrieve_team_members_after_team_access_check() {
        TeamMemberDto teamMemberDto = buildMembership(TEAM_ID);
        Page<TeamMemberDto> teamMemberDtoPage = new PageImpl<>(List.of(teamMemberDto));
        when(teamMemberListingService.retrieveTeamMembers(TEAM_ID, 1)).thenReturn(teamMemberDtoPage);

        TeamMemberListingResponse response = teamMemberManager.retrieveTeamMembers(TEAM_ID, 1);

        assertThat(response.getTeamMemberDtoList().getContent()).containsExactly(teamMemberDto);
        verify(teamAccessValidator).validateTeamAccess(CALLER, TEAM_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_team_members_without_team_access() {
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAccess(CALLER, TEAM_ID);

        assertThatThrownBy(() -> teamMemberManager.retrieveTeamMembers(TEAM_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamMemberListingService);
    }

    @Test
    void should_need_team_access_in_workspace_and_list_only_that_team() {
        Page<TeamMemberDto> emptyPage = Page.empty();
        when(teamMemberListingService.retrieveMembersOfTeamsInTeamAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID), 3)).thenReturn(emptyPage);

        TeamMemberListingResponse response = teamMemberManager.retrieveMembersOfTeamInWorkspace(WORKSPACE_ID, TEAM_ID, 3);

        assertThat(response.getTeamMemberDtoList().getContent()).isEmpty();
        verify(teamAccessValidator).validateTeamAccess(CALLER, WORKSPACE_ID, TEAM_ID);
        verify(teamMemberListingService).retrieveMembersOfTeamsInTeamAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID), 3);
    }

    @Test
    void should_refuse_one_team_without_team_access_before_the_listing() {
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAccess(CALLER, WORKSPACE_ID, TEAM_ID);

        assertThatThrownBy(() -> teamMemberManager.retrieveMembersOfTeamInWorkspace(WORKSPACE_ID, TEAM_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(teamMemberListingService);
    }

    @Test
    void should_list_members_of_every_team_the_caller_is_member_of_in_the_workspace() {
        List<TeamMemberDto> membershipsOfCaller = List.of(buildMembership(TEAM_ID), buildMembership(SECOND_TEAM_ID));
        Page<TeamMemberDto> emptyPage = Page.empty();
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(CALLER, WORKSPACE_ID)).thenReturn(membershipsOfCaller);
        when(teamMemberListingService.retrieveMembersOfTeamsInTeamAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID, SECOND_TEAM_ID), 0)).thenReturn(emptyPage);

        teamMemberManager.retrieveMembersOfEveryTeamOfCurrentAccountInWorkspace(WORKSPACE_ID, 0);

        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        verify(teamMemberListingService).retrieveMembersOfTeamsInTeamAndUsernameOrder(WORKSPACE_ID, List.of(TEAM_ID, SECOND_TEAM_ID), 0);
    }

    @Test
    void should_throw_exception_when_listing_members_of_every_team_without_workspace_access() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> teamMemberManager.retrieveMembersOfEveryTeamOfCurrentAccountInWorkspace(WORKSPACE_ID, 0))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamMemberRetrieveService, teamMemberListingService);
    }

    @Test
    void should_retrieve_memberships_of_caller_in_workspace() {
        List<TeamMemberDto> membershipsOfCaller = List.of(buildMembership(TEAM_ID));
        when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(CALLER, WORKSPACE_ID)).thenReturn(membershipsOfCaller);

        TeamMembershipsResponse response = teamMemberManager.retrieveMemberships(WORKSPACE_ID);

        assertThat(response.getTeamMemberDtoList()).isSameAs(membershipsOfCaller);
        verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_memberships_without_workspace_access() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> teamMemberManager.retrieveMemberships(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamMemberRetrieveService);
    }

    private AddTeamMemberRequest buildAddRequest() {
        AddTeamMemberRequest request = new AddTeamMemberRequest();
        request.setAccountId(NEW_MEMBER_ACCOUNT_ID);
        request.setTeamId(TEAM_ID);
        request.setRole(TeamMemberRoleType.MEMBER);
        return request;
    }

    private TeamDto buildTeam(TeamJoinMethodType joinMethod) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        teamDto.setJoinMethod(joinMethod);
        return teamDto;
    }

    private TeamMemberDto buildMembership(String teamId) {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamMemberId(TEAM_MEMBER_ID);
        teamMemberDto.setAccountId(CALLER);
        teamMemberDto.setWorkspaceId(WORKSPACE_ID);
        teamMemberDto.setTeamId(teamId);
        return teamMemberDto;
    }
}
