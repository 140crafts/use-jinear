package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeWorkspaceMemberVoConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";

    private final InitializeWorkspaceMemberVoConverter converter = Mappers.getMapper(InitializeWorkspaceMemberVoConverter.class);

    @Test
    void should_map() {
        WorkspaceInvitation invitation = new WorkspaceInvitation();
        invitation.setWorkspaceId(WORKSPACE_ID);
        invitation.setForRole(WorkspaceAccountRoleType.GUEST);

        InitializeWorkspaceMemberVo result = converter.convert(invitation, ACCOUNT_ID);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getRole()).isEqualTo(WorkspaceAccountRoleType.GUEST);
    }

    @Test
    void should_map_to_null_when_invitation_and_account_are_null() {
        InitializeWorkspaceMemberVo result = converter.convert(null, null);

        assertThat(result).isNull();
    }
}
