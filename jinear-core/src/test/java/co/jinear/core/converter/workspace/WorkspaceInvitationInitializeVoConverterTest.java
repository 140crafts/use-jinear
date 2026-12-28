package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.request.workspace.WorkspaceMemberInviteRequest;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInvitationInitializeVoConverterTest extends BaseTest {

    private static final String EMAIL = "invited@jinear.test";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INITIAL_PROJECT_ID = "project-1";
    private static final String INVITED_BY = "account-inviter";

    private final WorkspaceInvitationInitializeVoConverter converter = Mappers.getMapper(WorkspaceInvitationInitializeVoConverter.class);

    @Test
    void should_map() {
        WorkspaceMemberInviteRequest request = new WorkspaceMemberInviteRequest();
        request.setEmail(EMAIL);
        request.setWorkspaceId(WORKSPACE_ID);
        request.setInitialProjectId(INITIAL_PROJECT_ID);
        request.setForRole(WorkspaceAccountRoleType.ADMIN);
        request.setLocale(LocaleType.TR);

        WorkspaceInvitationInitializeVo result = converter.convert(request, INVITED_BY);

        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getInitialProjectId()).isEqualTo(INITIAL_PROJECT_ID);
        assertThat(result.getForRole()).isEqualTo(WorkspaceAccountRoleType.ADMIN);
        assertThat(result.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(result.getInvitedBy()).isEqualTo(INVITED_BY);
    }

    @Test
    void should_map_to_null_when_request_and_inviter_are_null() {
        WorkspaceInvitationInitializeVo result = converter.convert(null, null);

        assertThat(result).isNull();
    }
}
