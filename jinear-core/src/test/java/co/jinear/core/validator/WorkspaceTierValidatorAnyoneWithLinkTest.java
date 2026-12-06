package co.jinear.core.validator;

import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceInvitationListingService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkspaceTierValidatorAnyoneWithLinkTest {

    private final WorkspaceRetrieveService workspaceRetrieveService = Mockito.mock(WorkspaceRetrieveService.class);
    private final WorkspaceTierValidator workspaceTierValidator = new WorkspaceTierValidator(
            Mockito.mock(TeamRetrieveService.class), workspaceRetrieveService,
            Mockito.mock(WorkspaceMemberListingService.class), Mockito.mock(WorkspaceInvitationListingService.class));

    private void workspaceWithTier(WorkspaceTier workspaceTier) {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId("workspace-1");
        workspaceDto.setTier(workspaceTier);
        Mockito.when(workspaceRetrieveService.retrieveWorkspaceWithId("workspace-1")).thenReturn(workspaceDto);
    }

    @Test
    void aFreeWorkspaceCannotShareAMaterialWithAnyoneWithTheLink() {
        workspaceWithTier(WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierValidator.validateWorkspaceCanShareMaterialWithAnyoneWithLink("workspace-1", MaterialAccessType.ANYONE_WITH_LINK))
                .isInstanceOf(WorkspaceExceedsTierLimitsException.class)
                .hasMessage("workspace.tier.anyone-with-link-material-not-allowed");
    }

    @Test
    void aProWorkspaceCanShareAMaterialWithAnyoneWithTheLink() {
        workspaceWithTier(WorkspaceTier.PRO);

        assertThatCode(() -> workspaceTierValidator.validateWorkspaceCanShareMaterialWithAnyoneWithLink("workspace-1", MaterialAccessType.ANYONE_WITH_LINK))
                .doesNotThrowAnyException();
    }

    @Test
    void theOtherAccessTypesPassWithoutAWorkspaceLookup() {
        assertThatCode(() -> workspaceTierValidator.validateWorkspaceCanShareMaterialWithAnyoneWithLink("workspace-1", MaterialAccessType.WORKSPACE_MEMBERS))
                .doesNotThrowAnyException();

        Mockito.verifyNoInteractions(workspaceRetrieveService);
    }
}
