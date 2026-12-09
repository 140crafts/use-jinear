package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceMemberDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceMember;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.repository.WorkspaceMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class WorkspaceMemberRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_MEMBER_ID = "workspace-member-1";

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private WorkspaceMemberDtoConverter workspaceMemberDtoConverter;

    private WorkspaceMemberRetrieveService workspaceMemberRetrieveService;

    @BeforeEach
    void setUp() {
        workspaceMemberRetrieveService = new WorkspaceMemberRetrieveService(workspaceMemberRepository, workspaceMemberDtoConverter);
    }

    @Test
    void should_retrieve_role_of_account_in_workspace() {
        WorkspaceMember workspaceMember = buildMember(WorkspaceAccountRoleType.ADMIN);
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceMember));

        WorkspaceAccountRoleType role = workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(role).isEqualTo(WorkspaceAccountRoleType.ADMIN);
    }

    @Test
    void should_throw_exception_when_account_is_not_member() {
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_role_as_optional() {
        WorkspaceMember workspaceMember = buildMember(WorkspaceAccountRoleType.MEMBER);
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceMember));

        Optional<WorkspaceAccountRoleType> role = workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(role).contains(WorkspaceAccountRoleType.MEMBER);
    }

    @Test
    void should_return_empty_role_when_account_is_not_member() {
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());

        Optional<WorkspaceAccountRoleType> role = workspaceMemberRetrieveService.retrieveAccountWorkspaceRoleOptional(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(role).isEmpty();
    }

    @Test
    void should_retrieve_account_of_first_owner() {
        WorkspaceMember workspaceMember = buildMember(WorkspaceAccountRoleType.OWNER);
        when(workspaceMemberRepository.findFirstByWorkspaceIdAndRoleAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(Optional.of(workspaceMember));

        String ownerAccountId = workspaceMemberRetrieveService.retrieveWorkspaceOwnerAccountId(WORKSPACE_ID);

        assertThat(ownerAccountId).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_workspace_has_no_owner() {
        when(workspaceMemberRepository.findFirstByWorkspaceIdAndRoleAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceMemberRetrieveService.retrieveWorkspaceOwnerAccountId(WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_member_in_workspace() {
        WorkspaceMember workspaceMember = buildMember(WorkspaceAccountRoleType.MEMBER);
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        when(workspaceMemberRepository.findByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceMember));
        when(workspaceMemberDtoConverter.map(workspaceMember)).thenReturn(workspaceMemberDto);

        WorkspaceMemberDto result = workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID);

        assertThat(result).isSameAs(workspaceMemberDto);
    }

    @Test
    void should_throw_exception_when_member_is_not_in_workspace() {
        when(workspaceMemberRepository.findByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceMemberRetrieveService.retrieve(WORKSPACE_MEMBER_ID, WORKSPACE_ID))
                .isInstanceOf(NotFoundException.class);
    }

    private WorkspaceMember buildMember(WorkspaceAccountRoleType role) {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        workspaceMember.setAccountId(ACCOUNT_ID);
        workspaceMember.setWorkspaceId(WORKSPACE_ID);
        workspaceMember.setRole(role);
        return workspaceMember;
    }
}
