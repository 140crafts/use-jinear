package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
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
    private static final String PROJECT_ID = "project-1";
    private static final String PROJECT_USERNAME = "core";
    private static final String PROJECT_NAME = "Core";
    private static final String PROJECT_TAG = "COR";
    private static final List<String> PROJECT_IDS = List.of("project-1", "project-2");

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
    void should_list_all_workspace_projects_for_owner_and_admin(WorkspaceAccountRoleType role) {
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(role);
        when(projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(List.of(project));
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        List<ProjectDto> result = projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(projectDto);
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_list_only_projects_of_membership_for_member() {
        ProjectDto projectDto = new ProjectDto();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setProject(projectDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.MEMBER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(projectMemberDto));

        List<ProjectDto> result = projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(projectDto);
        verifyNoInteractions(projectRepository);
    }

    @Test
    void should_throw_exception_when_listing_projects_for_guest() {
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.GUEST);

        assertThatThrownBy(() -> projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectRepository, projectMemberRetrieveService);
    }

    @Test
    void should_retrieve_project_entity() {
        Project project = new Project();
        when(projectRepository.findByProjectIdAndPassiveIdIsNull(PROJECT_ID)).thenReturn(Optional.of(project));

        Project result = projectRetrieveService.retrieveEntity(PROJECT_ID);

        assertThat(result).isSameAs(project);
    }

    @Test
    void should_throw_exception_when_project_entity_is_not_found() {
        when(projectRepository.findByProjectIdAndPassiveIdIsNull(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveEntity(PROJECT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_project() {
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        when(projectRepository.findByProjectIdAndPassiveIdIsNull(PROJECT_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        ProjectDto result = projectRetrieveService.retrieveProject(PROJECT_ID);

        assertThat(result).isSameAs(projectDto);
    }

    @Test
    void should_throw_exception_when_project_is_not_found() {
        when(projectRepository.findByProjectIdAndPassiveIdIsNull(PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveProject(PROJECT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_project_by_username() {
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        when(projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(PROJECT_USERNAME, WORKSPACE_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        ProjectDto result = projectRetrieveService.retrieveActiveProjectByUsername(PROJECT_USERNAME, WORKSPACE_ID);

        assertThat(result).isSameAs(projectDto);
    }

    @Test
    void should_throw_exception_when_username_has_no_active_project() {
        when(projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(PROJECT_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveActiveProjectByUsername(PROJECT_USERNAME, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_project_by_username_as_optional() {
        when(projectRepository.findByUsernameAndWorkspaceIdAndPassiveIdIsNull(PROJECT_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        Optional<ProjectDto> result = projectRetrieveService.retrieveProjectByUsernameOptional(PROJECT_USERNAME, WORKSPACE_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_project_by_name_including_passives() {
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        when(projectRepository.findByNameAndWorkspaceId(PROJECT_NAME, WORKSPACE_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        Optional<ProjectDto> result = projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(PROJECT_NAME, WORKSPACE_ID);

        assertThat(result).containsSame(projectDto);
    }

    @Test
    void should_retrieve_project_by_tag() {
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        when(projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(PROJECT_TAG, WORKSPACE_ID)).thenReturn(Optional.of(project));
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        ProjectDto result = projectRetrieveService.retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID);

        assertThat(result).isSameAs(projectDto);
    }

    @Test
    void should_throw_exception_when_tag_has_no_project() {
        when(projectRepository.findByTagAndWorkspaceIdAndPassiveIdIsNull(PROJECT_TAG, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectRetrieveService.retrieveProjectByTag(PROJECT_TAG, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_check_project_existence_with_state() {
        when(projectRepository.existsByWorkspaceIdAndProjectIdAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ARCHIVED)).thenReturn(true);

        boolean exists = projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ARCHIVED);

        assertThat(exists).isTrue();
    }

    @Test
    void should_confirm_all_projects_are_active_in_workspace_when_counts_match() {
        when(projectRepository.countAllByWorkspaceIdAndProjectIdIsInAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_IDS, ProjectStateType.ACTIVE)).thenReturn(2L);

        boolean allActive = projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, PROJECT_IDS);

        assertThat(allActive).isTrue();
    }

    @Test
    void should_refuse_when_any_project_is_not_active_in_workspace() {
        when(projectRepository.countAllByWorkspaceIdAndProjectIdIsInAndProjectStateAndPassiveIdIsNull(WORKSPACE_ID, PROJECT_IDS, ProjectStateType.ACTIVE)).thenReturn(1L);

        boolean allActive = projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, PROJECT_IDS);

        assertThat(allActive).isFalse();
    }

    @Test
    void should_put_active_project_count_in_size_bucket() {
        when(projectRepository.countAllByPassiveIdIsNull()).thenReturn(6L);

        SizeBucket sizeBucket = projectRetrieveService.approximateActiveProjects();

        assertThat(sizeBucket).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
    }
}
