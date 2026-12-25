package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String TEAM_USERNAME = "core";
    private static final String TEAM_NAME = "Core";
    private static final String TEAM_TAG = "COR";
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private ProjectDtoConverter projectDtoConverter;

    private ProjectRetrieveService projectRetrieveService;

    @BeforeEach
    void setUp() {
        projectRetrieveService = new ProjectRetrieveService(projectRepository, workspaceMemberRetrieveService, projectMemberRetrieveService, projectDtoConverter);
    }

    @ParameterizedTest
    @EnumSource(value = WorkspaceAccountRoleType.class, names = {"OWNER", "ADMIN"})
    void should_list_all_workspace_teams_for_owner_and_admin(WorkspaceAccountRoleType role) {
        Project project = new Project();
        TeamDto teamDto = new TeamDto();
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(role);
        when(projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(List.of(project));
        when(projectDtoConverter.map(project)).thenReturn(teamDto);

        List<TeamDto> result = projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamDto);
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_list_only_teams_of_membership_for_member() {
        TeamDto teamDto = new TeamDto();
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeam(teamDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.MEMBER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(teamMemberDto));

        List<TeamDto> result = projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(teamDto);
        verifyNoInteractions(projectRepository);
    }

    @Test
    void should_throw_exception_when_listing_teams_for_guest() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.GUEST);

        assertThatThrownBy(() -> projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectRepository, projectMemberRetrieveService);
    }

    @Test
    void should_retrieve_team_entity() {
        Project project = new Project();
        when(projectRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.of(project));

        Project result = projectRetrieveService.retrieveEntity(TEAM_ID);

        assertThat(result).isSameAs(project);
    }

    @Test
    void should_throw_exception_when_team_entity_is_not_found() {
        when(projectRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveEntity(TEAM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team() {
        Project project = new Project();
        TeamDto teamDto = new TeamDto();
        when(projectRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(teamDto);

        TeamDto result = projectRetrieveService.retrieveProject(TEAM_ID);

        assertThat(result).isSameAs(teamDto);
    }

    @Test
    void should_throw_exception_when_team_is_not_found() {
        when(projectRepository.findByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveProject(TEAM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_team_by_username() {
        Project project = new Project();
        TeamDto teamDto = new TeamDto();
        when(projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(teamDto);

        TeamDto result = projectRetrieveService.retrieveActiveProjectByUsername(TEAM_USERNAME, WORKSPACE_ID);

        assertThat(result).isSameAs(teamDto);
    }

    @Test
    void should_throw_exception_when_username_has_no_active_team() {
        when(projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveActiveProjectByUsername(TEAM_USERNAME, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_team_by_username_as_optional() {
        when(projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        Optional<TeamDto> result = projectRetrieveService.retrieveProjectByUsernameOptional(TEAM_USERNAME, WORKSPACE_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_team_by_name_including_passives() {
        Project project = new Project();
        TeamDto teamDto = new TeamDto();
        when(projectRepository.findByNameAndWorkspaceId(TEAM_NAME, WORKSPACE_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(teamDto);

        Optional<TeamDto> result = projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(TEAM_NAME, WORKSPACE_ID);

        assertThat(result).containsSame(teamDto);
    }

    @Test
    void should_retrieve_team_by_tag() {
        Project project = new Project();
        TeamDto teamDto = new TeamDto();
        when(projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(TEAM_TAG, WORKSPACE_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(teamDto);

        TeamDto result = projectRetrieveService.retrieveProjectByTag(TEAM_TAG, WORKSPACE_ID);

        assertThat(result).isSameAs(teamDto);
    }

    @Test
    void should_throw_exception_when_tag_has_no_team() {
        when(projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(TEAM_TAG, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveProjectByTag(TEAM_TAG, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_check_team_existence_with_state() {
        when(projectRepository.existsByWorkspaceIdAndTeamIdAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, TEAM_ID, ProjectStateType.ARCHIVED)).thenReturn(true);

        boolean exists = projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, TEAM_ID, ProjectStateType.ARCHIVED);

        assertThat(exists).isTrue();
    }

    @Test
    void should_confirm_all_teams_are_active_in_workspace_when_counts_match() {
        when(projectRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, TEAM_IDS, ProjectStateType.ACTIVE)).thenReturn(2L);

        boolean allActive = projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS);

        assertThat(allActive).isTrue();
    }

    @Test
    void should_refuse_when_any_team_is_not_active_in_workspace() {
        when(projectRepository.countAllByWorkspaceIdAndTeamIdIsInAndTeamStateAndPassiveIdIsNull(WORKSPACE_ID, TEAM_IDS, ProjectStateType.ACTIVE)).thenReturn(1L);

        boolean allActive = projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS);

        assertThat(allActive).isFalse();
    }

    @Test
    void should_put_active_team_count_in_size_bucket() {
        when(projectRepository.countAllByPassiveIdIsNull()).thenReturn(6L);

        SizeBucket sizeBucket = projectRetrieveService.approximateActiveProjects();

        assertThat(sizeBucket).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
    }
}
