package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import co.jinear.core.model.vo.workspace.WorkspaceInvitationInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInvitationInitializeVoToEntityConverterTest extends BaseTest {

    private static final String EMAIL = "invited@jinear.test";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INITIAL_TEAM_ID = "team-1";
    private static final String INVITED_BY = "account-inviter";

    private final WorkspaceInvitationInitializeVoToEntityConverter converter = Mappers.getMapper(WorkspaceInvitationInitializeVoToEntityConverter.class);

    @Test
    void should_map_and_wait_for_answer() {
        WorkspaceInvitationInitializeVo vo = new WorkspaceInvitationInitializeVo();
        vo.setEmail(EMAIL);
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setInitialTeamId(INITIAL_TEAM_ID);
        vo.setInvitedBy(INVITED_BY);
        vo.setForRole(WorkspaceAccountRoleType.MEMBER);

        WorkspaceInvitation result = converter.convert(vo);

        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getInitialTeamId()).isEqualTo(INITIAL_TEAM_ID);
        assertThat(result.getInvitedBy()).isEqualTo(INVITED_BY);
        assertThat(result.getForRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        assertThat(result.getStatus()).isEqualTo(WorkspaceInvitationStatusType.WAITING_FOR_ANSWER);
    }

    @Test
    void should_map_to_null_when_vo_is_null() {
        WorkspaceInvitation result = converter.convert(null);

        assertThat(result).isNull();
    }
}
