package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.AccountDtoConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.entity.workspace.WorkspaceMember;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceMemberDtoDetailedConverterTest extends BaseTest {

    private static final String WORKSPACE_MEMBER_ID = "member-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private WorkspaceDtoConverter workspaceDtoConverter;
    @Mock
    private AccountDtoConverter accountDtoConverter;

    private WorkspaceMemberDtoDetailedConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceMemberDtoDetailedConverterImpl(workspaceDtoConverter, accountDtoConverter);
    }

    @Test
    void should_map_to_detailed() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        Workspace workspace = new Workspace();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        WorkspaceMember workspaceMember = new WorkspaceMember();
        workspaceMember.setWorkspaceMemberId(WORKSPACE_MEMBER_ID);
        workspaceMember.setWorkspaceId(WORKSPACE_ID);
        workspaceMember.setAccountId(ACCOUNT_ID);
        workspaceMember.setRole(WorkspaceAccountRoleType.OWNER);
        workspaceMember.setAccount(account);
        workspaceMember.setWorkspace(workspace);
        when(accountDtoConverter.map(account)).thenReturn(accountDto);
        when(workspaceDtoConverter.map(workspace)).thenReturn(workspaceDto);

        DetailedWorkspaceMemberDto result = converter.mapToDetailed(workspaceMember);

        assertThat(result.getWorkspaceMemberId()).isEqualTo(WORKSPACE_MEMBER_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getRole()).isEqualTo(WorkspaceAccountRoleType.OWNER);
        assertThat(result.getAccount()).isSameAs(accountDto);
        assertThat(result.getWorkspace()).isSameAs(workspaceDto);
    }

    @Test
    void should_map_to_null_when_member_is_null() {
        DetailedWorkspaceMemberDto result = converter.mapToDetailed(null);

        assertThat(result).isNull();
    }
}
