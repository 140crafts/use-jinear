package co.jinear.core.service.team.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.vo.team.member.TeamMemberAddVo;
import co.jinear.core.repository.TeamMemberRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamMemberServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String THIRD_ACCOUNT_ID = "account-3";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TeamRetrieveService teamRetrieveService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private TeamMemberConverter teamMemberConverter;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private PassiveService passiveService;

    private TeamMemberService teamMemberService;

    @BeforeEach
    void setUp() {
        teamMemberService = new TeamMemberService(
                teamMemberRepository,
                teamRetrieveService,
                workspaceMemberListingService,
                teamMemberConverter,
                teamMemberRetrieveService,
                passiveService
        );
    }

    @Test
    void should_save_team_member_with_workspace_of_team() {
        TeamMemberAddVo teamMemberAddVo = new TeamMemberAddVo();
        teamMemberAddVo.setAccountId(ACCOUNT_ID);
        teamMemberAddVo.setTeamId(TEAM_ID);
        teamMemberAddVo.setRole(TeamMemberRoleType.MEMBER);
        TeamMember teamMember = new TeamMember();
        TeamMember savedTeamMember = new TeamMember();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        when(teamMemberConverter.map(teamMemberAddVo)).thenReturn(teamMember);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(buildTeam());
        when(teamMemberRepository.saveAndFlush(teamMember)).thenReturn(savedTeamMember);
        when(teamMemberConverter.map(savedTeamMember)).thenReturn(teamMemberDto);

        TeamMemberDto result = teamMemberService.addTeamMember(teamMemberAddVo);

        assertThat(result).isSameAs(teamMemberDto);
        assertThat(teamMember.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_not_save_team_member_when_team_is_not_found() {
        TeamMemberAddVo teamMemberAddVo = new TeamMemberAddVo();
        teamMemberAddVo.setTeamId(TEAM_ID);
        TeamMember teamMember = new TeamMember();
        when(teamMemberConverter.map(teamMemberAddVo)).thenReturn(teamMember);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> teamMemberService.addTeamMember(teamMemberAddVo))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(teamMemberRepository);
    }

    @Test
    void should_passivize_team_member_with_new_passive() {
        TeamMember teamMember = new TeamMember();
        when(teamMemberRetrieveService.retrieveEntity(TEAM_MEMBER_ID)).thenReturn(teamMember);
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String passiveId = teamMemberService.removeTeamMember(TEAM_MEMBER_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(teamMember.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(teamMemberRepository).save(teamMember);
    }

    @Test
    void should_add_all_workspace_members_except_excluded_accounts() {
        TeamMemberDto firstSavedDto = new TeamMemberDto();
        TeamMemberDto secondSavedDto = new TeamMemberDto();
        TeamMember firstSaved = new TeamMember();
        TeamMember secondSaved = new TeamMember();
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(buildTeam());
        when(workspaceMemberListingService.listAllWorkspaceMembers(WORKSPACE_ID)).thenReturn(List.of(
                buildWorkspaceMember(ACCOUNT_ID),
                buildWorkspaceMember(OTHER_ACCOUNT_ID),
                buildWorkspaceMember(THIRD_ACCOUNT_ID)));
        when(teamMemberRepository.saveAll(anyList())).thenReturn(List.of(firstSaved, secondSaved));
        when(teamMemberConverter.map(firstSaved)).thenReturn(firstSavedDto);
        when(teamMemberConverter.map(secondSaved)).thenReturn(secondSavedDto);

        List<TeamMemberDto> result = teamMemberService.addAllFromWorkspace(TEAM_ID, List.of(ACCOUNT_ID));

        assertThat(result).containsExactly(firstSavedDto, secondSavedDto);
        ArgumentCaptor<List<TeamMember>> membersCaptor = ArgumentCaptor.captor();
        verify(teamMemberRepository).saveAll(membersCaptor.capture());
        List<TeamMember> newMembers = membersCaptor.getValue();
        assertThat(newMembers).extracting(TeamMember::getAccountId).containsExactly(OTHER_ACCOUNT_ID, THIRD_ACCOUNT_ID);
        assertThat(newMembers).extracting(TeamMember::getTeamId).containsOnly(TEAM_ID);
        assertThat(newMembers).extracting(TeamMember::getWorkspaceId).containsOnly(WORKSPACE_ID);
    }

    @Test
    void should_passivize_all_team_memberships_of_account() {
        TeamMember firstMembership = new TeamMember();
        TeamMember secondMembership = new TeamMember();
        List<TeamMember> memberships = List.of(firstMembership, secondMembership);
        when(teamMemberRepository.findAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(memberships);

        teamMemberService.removeAllTeamMembershipsOfAnAccount(ACCOUNT_ID, PASSIVE_ID);

        assertThat(memberships).extracting(TeamMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(teamMemberRepository).saveAll(memberships);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_passivize_all_members_of_team() {
        TeamMember firstMembership = new TeamMember();
        TeamMember secondMembership = new TeamMember();
        List<TeamMember> memberships = List.of(firstMembership, secondMembership);
        when(teamMemberRepository.findAllByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(memberships);

        teamMemberService.removeAllTeamMembersOfATeam(TEAM_ID, PASSIVE_ID);

        assertThat(memberships).extracting(TeamMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(teamMemberRepository).saveAll(memberships);
    }

    @Test
    void should_passivize_all_team_memberships_of_workspace() {
        TeamMember firstMembership = new TeamMember();
        TeamMember secondMembership = new TeamMember();
        List<TeamMember> memberships = List.of(firstMembership, secondMembership);
        when(teamMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(memberships);

        teamMemberService.removeAllTeamMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);

        assertThat(memberships).extracting(TeamMember::getPassiveId).containsOnly(PASSIVE_ID);
        verify(teamMemberRepository).saveAll(memberships);
    }

    private TeamDto buildTeam() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        return teamDto;
    }

    private WorkspaceMemberDto buildWorkspaceMember(String accountId) {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setAccountId(accountId);
        workspaceMemberDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceMemberDto;
    }
}
