package co.jinear.core.validator.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceInvitationListingService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceTierValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String EXCEEDS_LIMITS_MESSAGE = "workspace.tier.exceeds-limits";

    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private WorkspaceInvitationListingService workspaceInvitationListingService;

    private WorkspaceTierValidator workspaceTierValidator;

    @BeforeEach
    void setUp() {
        workspaceTierValidator = new WorkspaceTierValidator(
                projectRetrieveService,
                workspaceRetrieveService,
                workspaceMemberListingService,
                workspaceInvitationListingService
        );
    }

    @Test
    void should_pass_when_workspace_has_expected_tier() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);

        workspaceTierValidator.validateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
    }

    @Test
    void should_throw_exception_when_workspace_has_another_tier() {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_workspace_has_no_tier() {
        WorkspaceDto workspaceDto = buildWorkspace(null);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceTier(workspaceDto, WorkspaceTier.BASIC))
                .isInstanceOf(NoAccessException.class);
    }

    @ParameterizedTest
    @CsvSource({"0,0", "0,1", "1,0"})
    void should_let_basic_workspace_add_member_below_two_members_and_invitations(long activeMemberCount, long activeInvitationCount) {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);
        when(workspaceMemberListingService.workspaceActiveMemberCount(WORKSPACE_ID)).thenReturn(activeMemberCount);
        when(workspaceInvitationListingService.workspaceActiveMemberInvitationCount(WORKSPACE_ID)).thenReturn(activeInvitationCount);

        workspaceTierValidator.validateWorkspaceCanAddMember(WORKSPACE_ID);
    }

    @ParameterizedTest
    @CsvSource({"2,0", "1,1", "0,2", "2,1"})
    void should_refuse_basic_workspace_adding_member_at_two_members_and_invitations(long activeMemberCount, long activeInvitationCount) {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);
        when(workspaceMemberListingService.workspaceActiveMemberCount(WORKSPACE_ID)).thenReturn(activeMemberCount);
        when(workspaceInvitationListingService.workspaceActiveMemberInvitationCount(WORKSPACE_ID)).thenReturn(activeInvitationCount);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceCanAddMember(WORKSPACE_ID))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class)
                .hasMessage(EXCEEDS_LIMITS_MESSAGE);
    }

    @Test
    void should_let_pro_workspace_add_member_without_counting() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);

        workspaceTierValidator.validateWorkspaceCanAddMember(WORKSPACE_ID);

        verifyNoInteractions(workspaceMemberListingService, workspaceInvitationListingService);
    }

    @Test
    void should_refuse_file_upload_for_basic_workspace() {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceHasFileUploadAccess(WORKSPACE_ID))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class)
                .hasMessage(EXCEEDS_LIMITS_MESSAGE);
    }

    @Test
    void should_allow_file_upload_for_pro_workspace() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);

        workspaceTierValidator.validateWorkspaceHasFileUploadAccess(WORKSPACE_ID);
    }

    @Test
    void should_refuse_free_workspace_sharing_material_with_anyone_with_link() {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.ANYONE_WITH_LINK))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class)
                .hasMessage("workspace.tier.anyone-with-link-material-not-allowed");
    }

    @Test
    void should_let_pro_workspace_share_material_with_anyone_with_link() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);

        workspaceTierValidator.validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, MaterialAccessType.ANYONE_WITH_LINK);
    }

    @ParameterizedTest
    @EnumSource(value = MaterialAccessType.class, names = "ANYONE_WITH_LINK", mode = EnumSource.Mode.EXCLUDE)
    void should_pass_other_material_access_types_without_workspace_lookup(MaterialAccessType materialAccessType) {
        workspaceTierValidator.validateWorkspaceCanShareMaterialWithAnyoneWithLink(WORKSPACE_ID, materialAccessType);

        verifyNoInteractions(workspaceRetrieveService);
    }

    @Test
    void should_refuse_advanced_task_visibility_for_basic_workspace() {
        stubWorkspaceWithTier(WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(WORKSPACE_ID))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class)
                .hasMessage(EXCEEDS_LIMITS_MESSAGE);
    }

    @Test
    void should_allow_advanced_task_visibility_for_pro_workspace() {
        stubWorkspaceWithTier(WorkspaceTier.PRO);

        workspaceTierValidator.validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(WORKSPACE_ID);
    }

    @Test
    void should_check_workspace_of_project_for_advanced_task_visibility() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        stubWorkspaceWithTier(WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierValidator.validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(PROJECT_ID))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class);
    }

    private void stubWorkspaceWithTier(WorkspaceTier workspaceTier) {
        WorkspaceDto workspaceDto = buildWorkspace(workspaceTier);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
    }

    private WorkspaceDto buildWorkspace(WorkspaceTier workspaceTier) {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setTier(workspaceTier);
        return workspaceDto;
    }
}
