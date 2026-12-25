package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceDisplayPreferenceConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.workspace.WorkspaceDisplayPreference;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.repository.WorkspaceDisplayPreferenceRepository;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceDisplayPreferenceServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OTHER_WORKSPACE_ID = "workspace-2";
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";

    @Mock
    private WorkspaceDisplayPreferenceRepository workspaceDisplayPreferenceRepository;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceDisplayPreferenceConverter workspaceDisplayPreferenceConverter;
    @Mock
    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;

    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;

    @BeforeEach
    void setUp() {
        workspaceDisplayPreferenceService = new WorkspaceDisplayPreferenceService(
                workspaceDisplayPreferenceRepository,
                projectRetrieveService,
                workspaceDisplayPreferenceConverter,
                workspaceMemberRetrieveService,
                projectMemberRetrieveService,
                mediaRetrieveService
        );
    }

    @Test
    void should_retrieve_preference_with_roles_and_workspace_profile_picture() {
        WorkspaceDisplayPreference workspaceDisplayPreference = buildPreference(WORKSPACE_ID, PROJECT_ID);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = buildPreferenceDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID, ProjectMemberRoleType.MEMBER);
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreference));
        when(workspaceDisplayPreferenceConverter.map(workspaceDisplayPreference)).thenReturn(workspaceDisplayPreferenceDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.ADMIN);
        when(projectMemberRetrieveService.retrieveOptional(ACCOUNT_ID, PROJECT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.of(profilePicture));

        WorkspaceDisplayPreferenceDto result = workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspace(ACCOUNT_ID);

        assertThat(result.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.ADMIN);
        assertThat(result.getProjectRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
        assertThat(result.getWorkspace().getProfilePicture()).isSameAs(profilePicture);
    }

    @Test
    void should_leave_project_role_and_picture_empty_when_they_do_not_exist() {
        WorkspaceDisplayPreference workspaceDisplayPreference = buildPreference(WORKSPACE_ID, PROJECT_ID);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = buildPreferenceDto();
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreference));
        when(workspaceDisplayPreferenceConverter.map(workspaceDisplayPreference)).thenReturn(workspaceDisplayPreferenceDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.MEMBER);
        when(projectMemberRetrieveService.retrieveOptional(ACCOUNT_ID, PROJECT_ID)).thenReturn(Optional.empty());
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.empty());

        WorkspaceDisplayPreferenceDto result = workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspace(ACCOUNT_ID);

        assertThat(result.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        assertThat(result.getProjectRole()).isNull();
        assertThat(result.getWorkspace().getProfilePicture()).isNull();
    }

    @Test
    void should_throw_exception_when_account_has_no_preference() {
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspace(ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_account_has_no_preference() {
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        Optional<WorkspaceDisplayPreferenceDto> result = workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(workspaceDisplayPreferenceConverter, workspaceMemberRetrieveService);
    }

    @Test
    void should_return_preference_with_roles_as_optional() {
        WorkspaceDisplayPreference workspaceDisplayPreference = buildPreference(WORKSPACE_ID, PROJECT_ID);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = buildPreferenceDto();
        ProjectMemberDto projectMemberDto = buildMembership(PROJECT_ID, ProjectMemberRoleType.ADMIN);
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreference));
        when(workspaceDisplayPreferenceConverter.map(workspaceDisplayPreference)).thenReturn(workspaceDisplayPreferenceDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.OWNER);
        when(projectMemberRetrieveService.retrieveOptional(ACCOUNT_ID, PROJECT_ID)).thenReturn(Optional.of(projectMemberDto));
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.empty());

        Optional<WorkspaceDisplayPreferenceDto> result = workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID);

        assertThat(result).containsSame(workspaceDisplayPreferenceDto);
        assertThat(workspaceDisplayPreferenceDto.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.OWNER);
        assertThat(workspaceDisplayPreferenceDto.getProjectRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
    }

    @Test
    void should_create_preference_for_account_without_one() {
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        workspaceDisplayPreferenceService.setAccountPreferredWorkspace(ACCOUNT_ID, WORKSPACE_ID);

        ArgumentCaptor<WorkspaceDisplayPreference> preferenceCaptor = ArgumentCaptor.forClass(WorkspaceDisplayPreference.class);
        verify(workspaceDisplayPreferenceRepository).saveAndFlush(preferenceCaptor.capture());
        WorkspaceDisplayPreference savedPreference = preferenceCaptor.getValue();
        assertThat(savedPreference.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(savedPreference.getPreferredWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(savedPreference.getPreferredProjectId()).isNull();
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_keep_project_when_preferred_workspace_does_not_change() {
        WorkspaceDisplayPreference workspaceDisplayPreference = buildPreference(WORKSPACE_ID, PROJECT_ID);
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreference));

        workspaceDisplayPreferenceService.setAccountPreferredWorkspace(ACCOUNT_ID, WORKSPACE_ID);

        ArgumentCaptor<WorkspaceDisplayPreference> preferenceCaptor = ArgumentCaptor.forClass(WorkspaceDisplayPreference.class);
        verify(workspaceDisplayPreferenceRepository).saveAndFlush(preferenceCaptor.capture());
        assertThat(preferenceCaptor.getValue().getPreferredProjectId()).isEqualTo(PROJECT_ID);
        verifyNoInteractions(projectMemberRetrieveService);
    }

    @Test
    void should_switch_to_first_project_of_account_in_new_workspace() {
        WorkspaceDisplayPreference workspaceDisplayPreference = buildPreference(WORKSPACE_ID, PROJECT_ID);
        List<ProjectMemberDto> membershipsInNewWorkspace = List.of(buildMembership(OTHER_PROJECT_ID, ProjectMemberRoleType.MEMBER), buildMembership("project-3", ProjectMemberRoleType.ADMIN));
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreference));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, OTHER_WORKSPACE_ID)).thenReturn(membershipsInNewWorkspace);

        workspaceDisplayPreferenceService.setAccountPreferredWorkspace(ACCOUNT_ID, OTHER_WORKSPACE_ID);

        ArgumentCaptor<WorkspaceDisplayPreference> preferenceCaptor = ArgumentCaptor.forClass(WorkspaceDisplayPreference.class);
        verify(workspaceDisplayPreferenceRepository).saveAndFlush(preferenceCaptor.capture());
        WorkspaceDisplayPreference savedPreference = preferenceCaptor.getValue();
        assertThat(savedPreference.getPreferredWorkspaceId()).isEqualTo(OTHER_WORKSPACE_ID);
        assertThat(savedPreference.getPreferredProjectId()).isEqualTo(OTHER_PROJECT_ID);
    }

    @Test
    void should_set_preferred_project_and_its_workspace() {
        WorkspaceDisplayPreference workspaceDisplayPreference = buildPreference(WORKSPACE_ID, PROJECT_ID);
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(OTHER_PROJECT_ID);
        projectDto.setWorkspaceId(OTHER_WORKSPACE_ID);
        WorkspaceDisplayPreference savedPreference = new WorkspaceDisplayPreference();
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        workspaceDisplayPreferenceDto.setAccountId(ACCOUNT_ID);
        workspaceDisplayPreferenceDto.setPreferredWorkspaceId(OTHER_WORKSPACE_ID);
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreference));
        when(projectRetrieveService.retrieveProject(OTHER_PROJECT_ID)).thenReturn(projectDto);
        when(workspaceDisplayPreferenceRepository.save(workspaceDisplayPreference)).thenReturn(savedPreference);
        when(workspaceDisplayPreferenceConverter.map(savedPreference)).thenReturn(workspaceDisplayPreferenceDto);
        when(workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, OTHER_WORKSPACE_ID)).thenReturn(WorkspaceAccountRoleType.MEMBER);

        WorkspaceDisplayPreferenceDto result = workspaceDisplayPreferenceService.setAccountPreferredProjectId(ACCOUNT_ID, OTHER_PROJECT_ID);

        assertThat(result.getWorkspaceRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        assertThat(workspaceDisplayPreference.getPreferredWorkspaceId()).isEqualTo(OTHER_WORKSPACE_ID);
        assertThat(workspaceDisplayPreference.getPreferredProjectId()).isEqualTo(OTHER_PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_setting_project_without_preference() {
        when(workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceDisplayPreferenceService.setAccountPreferredProjectId(ACCOUNT_ID, PROJECT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectRetrieveService);
        verify(workspaceDisplayPreferenceRepository, never()).save(any(WorkspaceDisplayPreference.class));
    }

    private WorkspaceDisplayPreference buildPreference(String workspaceId, String projectId) {
        WorkspaceDisplayPreference workspaceDisplayPreference = new WorkspaceDisplayPreference();
        workspaceDisplayPreference.setAccountId(ACCOUNT_ID);
        workspaceDisplayPreference.setPreferredWorkspaceId(workspaceId);
        workspaceDisplayPreference.setPreferredProjectId(projectId);
        return workspaceDisplayPreference;
    }

    private WorkspaceDisplayPreferenceDto buildPreferenceDto() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        workspaceDisplayPreferenceDto.setAccountId(ACCOUNT_ID);
        workspaceDisplayPreferenceDto.setPreferredWorkspaceId(WORKSPACE_ID);
        workspaceDisplayPreferenceDto.setPreferredProjectId(PROJECT_ID);
        workspaceDisplayPreferenceDto.setWorkspace(workspaceDto);
        return workspaceDisplayPreferenceDto;
    }

    private ProjectMemberDto buildMembership(String projectId, ProjectMemberRoleType role) {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setAccountId(ACCOUNT_ID);
        projectMemberDto.setProjectId(projectId);
        projectMemberDto.setRole(role);
        return projectMemberDto;
    }
}
