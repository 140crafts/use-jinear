package co.jinear.core.validator.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.service.workspace.member.WorkspaceInvitationListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class WorkspaceInvitationValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String EMAIL = "guest@jinear.test";

    @Mock
    private WorkspaceInvitationListingService workspaceInvitationListingService;

    private WorkspaceInvitationValidator workspaceInvitationValidator;

    @BeforeEach
    void setUp() {
        workspaceInvitationValidator = new WorkspaceInvitationValidator(workspaceInvitationListingService);
    }

    @Test
    void should_pass_when_no_active_invitation_exists() {
        when(workspaceInvitationListingService.checkActiveInviteExists(WORKSPACE_ID, EMAIL)).thenReturn(false);

        workspaceInvitationValidator.validateActiveInviteExists(WORKSPACE_ID, EMAIL);
    }

    @Test
    void should_throw_exception_when_active_invitation_exists() {
        when(workspaceInvitationListingService.checkActiveInviteExists(WORKSPACE_ID, EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> workspaceInvitationValidator.validateActiveInviteExists(WORKSPACE_ID, EMAIL))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.invitation.active-invitation-exists");
    }
}
