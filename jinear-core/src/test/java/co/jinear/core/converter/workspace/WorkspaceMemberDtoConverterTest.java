package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.AccountDtoConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.workspace.WorkspaceMember;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceMemberDtoConverterTest extends BaseTest {

    private static final String WORKSPACE_MEMBER_ID = "member-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private AccountDtoConverter accountDtoConverter;

    private WorkspaceMemberDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceMemberDtoConverterImpl(accountDtoConverter);
    }

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        WorkspaceMember workspaceMember = new WorkspaceMember();
        workspaceMember.setWorkspaceMemberId(WORKSPACE_MEMBER_ID);
        workspaceMember.setWorkspaceId(WORKSPACE_ID);
        workspaceMember.setAccountId(ACCOUNT_ID);
        workspaceMember.setRole(WorkspaceAccountRoleType.ADMIN);
        workspaceMember.setCreatedDate(createdDate);
        workspaceMember.setPassiveId(PASSIVE_ID);
        workspaceMember.setAccount(account);
        when(accountDtoConverter.map(account)).thenReturn(accountDto);

        WorkspaceMemberDto result = converter.map(workspaceMember);

        assertThat(result.getWorkspaceMemberId()).isEqualTo(WORKSPACE_MEMBER_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getRole()).isEqualTo(WorkspaceAccountRoleType.ADMIN);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(result.getAccount()).isSameAs(accountDto);
    }

    @Test
    void should_map_to_null_when_member_is_null() {
        WorkspaceMemberDto result = converter.map(null);

        assertThat(result).isNull();
    }
}
