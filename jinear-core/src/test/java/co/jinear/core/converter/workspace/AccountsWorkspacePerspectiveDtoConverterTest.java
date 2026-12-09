package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.workspace.AccountsWorkspacePerspectiveDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountsWorkspacePerspectiveDtoConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TITLE = "Jinear";
    private static final String DESCRIPTION = "Workspace description";
    private static final String USERNAME = "jinear";

    private final AccountsWorkspacePerspectiveDtoConverter converter = new AccountsWorkspacePerspectiveDtoConverter();

    @Test
    void should_convert_workspace_fields_and_member_role() {
        WorkspaceSettingDto settings = new WorkspaceSettingDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setTitle(TITLE);
        workspaceDto.setDescription(DESCRIPTION);
        workspaceDto.setTier(WorkspaceTier.PRO);
        workspaceDto.setUsername(USERNAME);
        workspaceDto.setSettings(settings);
        workspaceDto.setProfilePicture(profilePicture);
        DetailedWorkspaceMemberDto detailedWorkspaceMemberDto = new DetailedWorkspaceMemberDto();
        detailedWorkspaceMemberDto.setRole(WorkspaceAccountRoleType.ADMIN);
        detailedWorkspaceMemberDto.setWorkspace(workspaceDto);

        AccountsWorkspacePerspectiveDto result = converter.convert(detailedWorkspaceMemberDto);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTitle()).isEqualTo(TITLE);
        assertThat(result.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(result.getTier()).isEqualTo(WorkspaceTier.PRO);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getSettings()).isSameAs(settings);
        assertThat(result.getProfilePicture()).isSameAs(profilePicture);
        assertThat(result.getRole()).isEqualTo(WorkspaceAccountRoleType.ADMIN);
    }
}
