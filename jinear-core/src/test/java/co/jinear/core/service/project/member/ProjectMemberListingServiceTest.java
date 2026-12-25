package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMemberListingServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private ProjectMemberConverter projectMemberConverter;

    private ProjectMemberListingService projectMemberListingService;

    @BeforeEach
    void setUp() {
        projectMemberListingService = new ProjectMemberListingService(projectMemberRepository, accountRetrieveService, mediaRetrieveService, projectMemberConverter);
    }

    @Test
    void should_list_team_members_in_pages_of_five_hundred_with_account_and_profile_picture() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = buildMemberDto();
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        PageRequest pageRequest = PageRequest.of(1, 500);
        Page<ProjectMember> memberPage = new PageImpl<>(List.of(projectMember), pageRequest, 501);
        when(projectMemberRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(TEAM_ID, pageRequest)).thenReturn(memberPage);
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);
        when(accountRetrieveService.retrieveOptional(ACCOUNT_ID)).thenReturn(Optional.of(accountDto));
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.of(profilePicture));

        Page<TeamMemberDto> result = projectMemberListingService.retrieveProjectMembers(TEAM_ID, 1);

        assertThat(result.getContent()).containsExactly(teamMemberDto);
        assertThat(result.getTotalElements()).isEqualTo(501);
        assertThat(teamMemberDto.getAccount()).isSameAs(accountDto);
        assertThat(accountDto.getProfilePicture()).isSameAs(profilePicture);
    }

    @Test
    void should_leave_account_empty_when_member_account_is_not_found() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = buildMemberDto();
        PageRequest pageRequest = PageRequest.of(0, 500);
        Page<ProjectMember> memberPage = new PageImpl<>(List.of(projectMember), pageRequest, 1);
        when(projectMemberRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(TEAM_ID, pageRequest)).thenReturn(memberPage);
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);
        when(accountRetrieveService.retrieveOptional(ACCOUNT_ID)).thenReturn(Optional.empty());

        Page<TeamMemberDto> result = projectMemberListingService.retrieveProjectMembers(TEAM_ID, 0);

        assertThat(result.getContent().getFirst().getAccount()).isNull();
        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_list_members_of_teams_in_pages_of_hundred_without_account_lookup() {
        ProjectMember projectMember = new ProjectMember();
        TeamMemberDto teamMemberDto = buildMemberDto();
        PageRequest pageRequest = PageRequest.of(2, 100);
        Page<ProjectMember> memberPage = new PageImpl<>(List.of(projectMember), pageRequest, 201);
        when(projectMemberRepository.findAllInTeamsOfWorkspaceOrderedByTeamAndUsername(WORKSPACE_ID, TEAM_IDS, pageRequest)).thenReturn(memberPage);
        when(projectMemberConverter.map(projectMember)).thenReturn(teamMemberDto);

        Page<TeamMemberDto> result = projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, TEAM_IDS, 2);

        assertThat(result.getContent()).containsExactly(teamMemberDto);
        assertThat(result.getTotalElements()).isEqualTo(201);
        verifyNoInteractions(accountRetrieveService, mediaRetrieveService);
    }

    @Test
    void should_return_empty_page_without_query_when_account_has_no_teams() {
        Page<TeamMemberDto> result = projectMemberListingService.retrieveMembersOfProjectsInProjectAndUsernameOrder(WORKSPACE_ID, List.of(), 3);

        assertThat(result).isEmpty();
        assertThat(result.getPageable()).isEqualTo(PageRequest.of(3, 100));
        verifyNoInteractions(projectMemberRepository, projectMemberConverter);
    }

    private TeamMemberDto buildMemberDto() {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setAccountId(ACCOUNT_ID);
        teamMemberDto.setTeamId(TEAM_ID);
        return teamMemberDto;
    }
}
