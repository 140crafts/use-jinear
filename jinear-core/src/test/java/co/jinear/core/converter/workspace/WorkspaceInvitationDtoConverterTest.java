package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationDto;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceInvitationDtoConverterTest extends BaseTest {

    private static final String INVITATION_ID = "invitation-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INVITED_BY = "account-inviter";
    private static final String ACCOUNT_ID = "account-invited";
    private static final String EMAIL = "invited@jinear.test";

    private final WorkspaceInvitationDtoConverter converter = Mappers.getMapper(WorkspaceInvitationDtoConverter.class);

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        WorkspaceInvitation invitation = new WorkspaceInvitation();
        invitation.setWorkspaceInvitationId(INVITATION_ID);
        invitation.setWorkspaceId(WORKSPACE_ID);
        invitation.setInvitedBy(INVITED_BY);
        invitation.setAccountId(ACCOUNT_ID);
        invitation.setEmail(EMAIL);
        invitation.setStatus(WorkspaceInvitationStatusType.ACCEPTED);
        invitation.setCreatedDate(createdDate);

        WorkspaceInvitationDto result = converter.convert(invitation);

        assertThat(result.getWorkspaceInvitationId()).isEqualTo(INVITATION_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getInvitedBy()).isEqualTo(INVITED_BY);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getStatus()).isEqualTo(WorkspaceInvitationStatusType.ACCEPTED);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
    }

    @Test
    void should_map_to_null_when_invitation_is_null() {
        WorkspaceInvitationDto result = converter.convert(null);

        assertThat(result).isNull();
    }
}
