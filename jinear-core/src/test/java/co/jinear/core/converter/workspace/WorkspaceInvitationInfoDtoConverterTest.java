package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationDto;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationInfoDto;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceInvitationInfoDtoConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String INVITED_BY = "account-inviter";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private WorkspaceInvitationDtoConverter workspaceInvitationDtoConverter;

    private WorkspaceInvitationInfoDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceInvitationInfoDtoConverter(
                workspaceRetrieveService,
                accountRetrieveService,
                workspaceInvitationDtoConverter
        );
    }

    @Test
    void should_combine_workspace_inviter_and_invitation() {
        WorkspaceInvitation invitation = new WorkspaceInvitation();
        invitation.setWorkspaceId(WORKSPACE_ID);
        invitation.setInvitedBy(INVITED_BY);
        WorkspaceDto workspaceDto = new WorkspaceDto();
        PlainAccountProfileDto inviterProfileDto = new PlainAccountProfileDto();
        WorkspaceInvitationDto invitationDto = new WorkspaceInvitationDto();
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(accountRetrieveService.retrievePlainAccountProfile(INVITED_BY)).thenReturn(inviterProfileDto);
        when(workspaceInvitationDtoConverter.convert(invitation)).thenReturn(invitationDto);

        WorkspaceInvitationInfoDto result = converter.convert(invitation);

        assertThat(result.getWorkspaceDto()).isSameAs(workspaceDto);
        assertThat(result.getAccountDto()).isSameAs(inviterProfileDto);
        assertThat(result.getInvitationDto()).isSameAs(invitationDto);
        InOrder inOrder = Mockito.inOrder(workspaceRetrieveService, accountRetrieveService, workspaceInvitationDtoConverter);
        inOrder.verify(workspaceRetrieveService).retrieveWorkspaceWithId(WORKSPACE_ID);
        inOrder.verify(accountRetrieveService).retrievePlainAccountProfile(INVITED_BY);
        inOrder.verify(workspaceInvitationDtoConverter).convert(invitation);
        inOrder.verifyNoMoreInteractions();
    }
}
