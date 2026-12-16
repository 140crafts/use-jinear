package co.jinear.core.manager.management;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.request.management.AdminTeamMemberAddRequest;
import co.jinear.core.model.request.management.AdminTeamRenameRequest;
import co.jinear.core.model.request.team.TeamInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.model.response.team.TeamMemberListingResponse;
import co.jinear.core.model.response.team.TeamResponse;
import co.jinear.core.model.vo.team.TeamInitializeVo;
import co.jinear.core.model.vo.team.member.TeamMemberAddVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.team.TeamDeleteService;
import co.jinear.core.service.team.TeamInitializeService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.TeamUpdateService;
import co.jinear.core.service.team.member.TeamMemberListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.team.member.TeamMemberService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminTeamManagerTest extends BaseTest {

    private static final String ADMIN_ACCOUNT_ID = "admin-account-1";
    private static final String TARGET_ACCOUNT_ID = "target-account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TEAM_MEMBER_ID = "team-member-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private TeamInitializeService teamInitializeService;
    @Mock
    private TeamInitializeVoConverter teamInitializeVoConverter;
    @Mock
    private TeamUpdateService teamUpdateService;
    @Mock
    private TeamDeleteService teamDeleteService;
    @Mock
    private TeamMemberListingService teamMemberListingService;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private TeamMemberService teamMemberService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private AdminTeamManager adminTeamManager;

    @BeforeEach
    void setUp() {
        adminTeamManager = new AdminTeamManager(
                sessionInfoService,
                teamRetrieveService,
                teamInitializeService,
                teamInitializeVoConverter,
                teamUpdateService,
                teamDeleteService,
                teamMemberListingService,
                teamMemberRetrieveService,
                teamMemberService,
                workspaceRetrieveService,
                workspaceMemberRetrieveService,
                workspaceMemberService,
                accountRetrieveService
        );
    }

    @Test
    void should_retrieve_workspace_teams_after_the_workspace_is_checked() {
        TeamDto teamDto = new TeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamRetrieveService.retrieveWorkspaceTeams(WORKSPACE_ID)).thenReturn(List.of(teamDto));

        TeamListingResponse response = adminTeamManager.retrieveWorkspaceTeams(WORKSPACE_ID);

        assertThat(response.getTeamDtoList()).containsExactly(teamDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceRetrieveService, teamRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(teamRetrieveService).retrieveWorkspaceTeams(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_teams_when_workspace_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThatThrownBy(() -> adminTeamManager.retrieveWorkspaceTeams(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(teamRetrieveService);
    }

    @Test
    void should_initialize_team_initialized_by_the_admin_after_the_workspace_is_checked() {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        TeamInitializeVo teamInitializeVo = new TeamInitializeVo();
        TeamDto teamDto = new TeamDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamInitializeVoConverter.map(request, ADMIN_ACCOUNT_ID)).thenReturn(teamInitializeVo);
        when(teamInitializeService.initializeTeam(teamInitializeVo)).thenReturn(teamDto);

        TeamResponse response = adminTeamManager.initializeTeam(request);

        assertThat(response.getTeamDto()).isSameAs(teamDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceRetrieveService, teamInitializeVoConverter, teamInitializeService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(teamInitializeVoConverter).map(request, ADMIN_ACCOUNT_ID);
        inOrder.verify(teamInitializeService).initializeTeam(teamInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_initialize_team_when_workspace_does_not_exist() {
        TeamInitializeRequest request = new TeamInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThatThrownBy(() -> adminTeamManager.initializeTeam(request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(teamInitializeVoConverter, teamInitializeService);
    }

    @Test
    void should_rename_team() {
        AdminTeamRenameRequest request = new AdminTeamRenameRequest();
        request.setName("Renamed");
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminTeamManager.renameTeam(TEAM_ID, request);

        assertThat(response).isNotNull();
        verify(teamUpdateService).updateTeamName(TEAM_ID, "Renamed");
    }

    @Test
    void should_delete_team_on_behalf_of_the_admin() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminTeamManager.deleteTeam(TEAM_ID);

        assertThat(response).isNotNull();
        verify(teamDeleteService).deleteTeam(TEAM_ID, ADMIN_ACCOUNT_ID);
    }

    @Test
    void should_retrieve_team_members_after_the_team_is_checked() {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        Page<TeamMemberDto> teamMemberDtoPage = new PageImpl<>(List.of(teamMemberDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamMemberListingService.retrieveTeamMembers(TEAM_ID, 1)).thenReturn(teamMemberDtoPage);

        TeamMemberListingResponse response = adminTeamManager.retrieveTeamMembers(TEAM_ID, 1);

        assertThat(response.getTeamMemberDtoList().getContent()).containsExactly(teamMemberDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, teamRetrieveService, teamMemberListingService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(teamRetrieveService).retrieveTeam(TEAM_ID);
        inOrder.verify(teamMemberListingService).retrieveTeamMembers(TEAM_ID, 1);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_retrieve_team_members_when_team_does_not_exist() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        doThrow(new NotFoundException()).when(teamRetrieveService).retrieveTeam(TEAM_ID);

        assertThatThrownBy(() -> adminTeamManager.retrieveTeamMembers(TEAM_ID, 0))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(teamMemberListingService);
    }

    @Test
    void should_add_team_member_when_account_is_a_workspace_member_and_not_a_team_member() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(teamMemberRetrieveService.isAccountTeamMember(TARGET_ACCOUNT_ID, TEAM_ID)).thenReturn(false);

        BaseResponse response = adminTeamManager.addTeamMember(TEAM_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<TeamMemberAddVo> captor = ArgumentCaptor.forClass(TeamMemberAddVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, teamRetrieveService, accountRetrieveService, workspaceMemberService, teamMemberRetrieveService, teamMemberService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(teamRetrieveService).retrieveTeam(TEAM_ID);
        inOrder.verify(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);
        inOrder.verify(workspaceMemberService).validateAccountWorkspaceMember(TARGET_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(teamMemberRetrieveService).isAccountTeamMember(TARGET_ACCOUNT_ID, TEAM_ID);
        inOrder.verify(teamMemberService).addTeamMember(captor.capture());
        inOrder.verifyNoMoreInteractions();
        TeamMemberAddVo addVo = captor.getValue();
        assertThat(addVo.getAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(addVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(addVo.getRole()).isEqualTo(TeamMemberRoleType.ADMIN);
    }

    @Test
    void should_not_add_team_member_when_account_is_not_a_workspace_member() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceMemberService).validateAccountWorkspaceMember(TARGET_ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> adminTeamManager.addTeamMember(TEAM_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(teamMemberService, teamMemberRetrieveService);
    }

    @Test
    void should_not_add_team_member_when_account_is_already_a_team_member() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(teamMemberRetrieveService.isAccountTeamMember(TARGET_ACCOUNT_ID, TEAM_ID)).thenReturn(true);

        assertThatThrownBy(() -> adminTeamManager.addTeamMember(TEAM_ID, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.account-already-member");

        verifyNoInteractions(teamMemberService);
    }

    @Test
    void should_not_add_team_member_when_account_does_not_exist() {
        AdminTeamMemberAddRequest request = memberAddRequest();
        TeamDto teamDto = new TeamDto();
        teamDto.setWorkspaceId(WORKSPACE_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        doThrow(new NotFoundException()).when(accountRetrieveService).retrieve(TARGET_ACCOUNT_ID);

        assertThatThrownBy(() -> adminTeamManager.addTeamMember(TEAM_ID, request))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceMemberService, teamMemberService);
    }

    @Test
    void should_remove_team_member() {
        when(sessionInfoService.currentAccountId()).thenReturn(ADMIN_ACCOUNT_ID);

        BaseResponse response = adminTeamManager.removeTeamMember(TEAM_MEMBER_ID);

        assertThat(response).isNotNull();
        verify(teamMemberService).removeTeamMember(TEAM_MEMBER_ID);
    }

    private AdminTeamMemberAddRequest memberAddRequest() {
        AdminTeamMemberAddRequest request = new AdminTeamMemberAddRequest();
        request.setAccountId(TARGET_ACCOUNT_ID);
        request.setRole(TeamMemberRoleType.ADMIN);
        return request;
    }
}
