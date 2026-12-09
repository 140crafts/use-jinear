package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.workspace.WorkspaceMember;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.vo.workspace.DeleteWorkspaceMemberVo;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.repository.WorkspaceMemberRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceMemberServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_MEMBER_ID = "workspace-member-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final List<WorkspaceAccountRoleType> ADMIN_ROLES = List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN);

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private PassiveService passiveService;

    private WorkspaceMemberService workspaceMemberService;

    @BeforeEach
    void setUp() {
        workspaceMemberService = new WorkspaceMemberService(workspaceMemberRepository, passiveService);
    }

    @Test
    void should_save_new_member_with_role() {
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = new InitializeWorkspaceMemberVo();
        initializeWorkspaceMemberVo.setAccountId(ACCOUNT_ID);
        initializeWorkspaceMemberVo.setWorkspaceId(WORKSPACE_ID);
        initializeWorkspaceMemberVo.setRole(WorkspaceAccountRoleType.MEMBER);
        when(workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        workspaceMemberService.initializeWorkspaceMember(initializeWorkspaceMemberVo);

        ArgumentCaptor<WorkspaceMember> memberCaptor = ArgumentCaptor.forClass(WorkspaceMember.class);
        verify(workspaceMemberRepository).saveAndFlush(memberCaptor.capture());
        WorkspaceMember workspaceMember = memberCaptor.getValue();
        assertThat(workspaceMember.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(workspaceMember.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceMember.getRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
    }

    @Test
    void should_throw_exception_when_initializing_existing_member() {
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = new InitializeWorkspaceMemberVo();
        initializeWorkspaceMemberVo.setAccountId(ACCOUNT_ID);
        initializeWorkspaceMemberVo.setWorkspaceId(WORKSPACE_ID);
        when(workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        assertThatThrownBy(() -> workspaceMemberService.initializeWorkspaceMember(initializeWorkspaceMemberVo))
                .isInstanceOf(BusinessException.class);

        verify(workspaceMemberRepository, never()).saveAndFlush(any(WorkspaceMember.class));
    }

    @Test
    void should_delete_member_by_id_with_new_passive() {
        WorkspaceMember workspaceMember = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);
        when(workspaceMemberRepository.findByWorkspaceMemberIdAndPassiveIdIsNull(WORKSPACE_MEMBER_ID)).thenReturn(Optional.of(workspaceMember));
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String passiveId = workspaceMemberService.deleteWorkspaceMember(WORKSPACE_MEMBER_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(workspaceMember.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(workspaceMemberRepository).save(workspaceMember);
    }

    @Test
    void should_throw_exception_when_deleting_unknown_member_id() {
        when(workspaceMemberRepository.findByWorkspaceMemberIdAndPassiveIdIsNull(WORKSPACE_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceMemberService.deleteWorkspaceMember(WORKSPACE_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService);
    }

    @Test
    void should_delete_member_by_account_and_workspace() {
        WorkspaceMember workspaceMember = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);
        DeleteWorkspaceMemberVo deleteWorkspaceMemberVo = new DeleteWorkspaceMemberVo();
        deleteWorkspaceMemberVo.setAccountId(ACCOUNT_ID);
        deleteWorkspaceMemberVo.setWorkspaceId(WORKSPACE_ID);
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(workspaceMember));
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);

        String passiveId = workspaceMemberService.deleteWorkspaceMember(deleteWorkspaceMemberVo);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(workspaceMember.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_throw_exception_when_deleting_membership_that_does_not_exist() {
        DeleteWorkspaceMemberVo deleteWorkspaceMemberVo = new DeleteWorkspaceMemberVo();
        deleteWorkspaceMemberVo.setAccountId(ACCOUNT_ID);
        deleteWorkspaceMemberVo.setWorkspaceId(WORKSPACE_ID);
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceMemberService.deleteWorkspaceMember(deleteWorkspaceMemberVo))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_report_owner_when_owner_role_count_is_positive() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(1L);

        boolean owner = workspaceMemberService.isAccountWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(owner).isTrue();
    }

    @Test
    void should_report_not_owner_when_owner_role_count_is_zero() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(0L);

        boolean owner = workspaceMemberService.isAccountWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(owner).isFalse();
    }

    @Test
    void should_pass_membership_check_for_member() {
        when(workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        workspaceMemberService.validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_is_not_member() {
        when(workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> workspaceMemberService.validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");
    }

    @Test
    void should_pass_not_member_check_for_outsider() {
        when(workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        workspaceMemberService.validateAccountIsNotWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_report_admin_access_when_owner_or_admin_role_exists() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES)).thenReturn(1L);

        boolean adminAccess = workspaceMemberService.doesAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(adminAccess).isTrue();
    }

    @Test
    void should_report_no_admin_access_when_no_owner_or_admin_role_exists() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES)).thenReturn(0L);

        boolean adminAccess = workspaceMemberService.doesAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(adminAccess).isFalse();
    }

    @Test
    void should_pass_admin_access_check_for_admin() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES)).thenReturn(1L);

        workspaceMemberService.validateAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_has_no_admin_access() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES)).thenReturn(0L);

        assertThatThrownBy(() -> workspaceMemberService.validateAccountHaveWorkspaceAdminAccess(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_pass_role_check_when_account_has_one_of_roles() {
        List<WorkspaceAccountRoleType> roleTypes = List.of(WorkspaceAccountRoleType.MEMBER);
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, roleTypes)).thenReturn(1L);

        workspaceMemberService.validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, roleTypes);
    }

    @Test
    void should_throw_exception_when_account_has_none_of_roles() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES)).thenReturn(0L);

        assertThatThrownBy(() -> workspaceMemberService.validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_throw_exception_when_account_is_owner_in_not_owner_check() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(1L);

        assertThatThrownBy(() -> workspaceMemberService.validateAccountIsNotWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_pass_not_owner_check_for_member() {
        when(workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, WorkspaceAccountRoleType.OWNER)).thenReturn(0L);

        workspaceMemberService.validateAccountIsNotWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_remove_all_memberships_of_account_with_given_passive() {
        WorkspaceMember firstMembership = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);
        WorkspaceMember secondMembership = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);
        when(workspaceMemberRepository.findAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(List.of(firstMembership, secondMembership));

        workspaceMemberService.removeAllMembershipsOfAnAccount(ACCOUNT_ID, PASSIVE_ID);

        assertThat(firstMembership.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(secondMembership.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(workspaceMemberRepository).save(firstMembership);
        verify(workspaceMemberRepository).save(secondMembership);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_remove_all_memberships_of_workspace_with_given_passive() {
        WorkspaceMember ownerMembership = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.OWNER);
        WorkspaceMember memberMembership = buildMember(OTHER_ACCOUNT_ID, WorkspaceAccountRoleType.MEMBER);
        when(workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(List.of(ownerMembership, memberMembership));

        workspaceMemberService.removeAllMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);

        assertThat(ownerMembership.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(memberMembership.getPassiveId()).isEqualTo(PASSIVE_ID);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_pass_when_every_account_is_member() {
        Set<String> accountIds = Set.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(workspaceMemberRepository.countAllByWorkspaceIdAndAccountIdIsInAndPassiveIdIsNull(WORKSPACE_ID, accountIds)).thenReturn(2L);

        workspaceMemberService.validateAllHasAccess(WORKSPACE_ID, accountIds);
    }

    @Test
    void should_throw_exception_when_any_account_is_not_member() {
        Set<String> accountIds = Set.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(workspaceMemberRepository.countAllByWorkspaceIdAndAccountIdIsInAndPassiveIdIsNull(WORKSPACE_ID, accountIds)).thenReturn(1L);

        assertThatThrownBy(() -> workspaceMemberService.validateAllHasAccess(WORKSPACE_ID, accountIds))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_report_member_id_in_workspace() {
        when(workspaceMemberRepository.existsByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull(WORKSPACE_MEMBER_ID, WORKSPACE_ID)).thenReturn(true);

        boolean exists = workspaceMemberService.checkWorkspaceMemberExistsInWorkspace(WORKSPACE_MEMBER_ID, WORKSPACE_ID);

        assertThat(exists).isTrue();
    }

    @Test
    void should_count_members_with_role() {
        when(workspaceMemberRepository.countAllByWorkspaceIdAndRoleAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceAccountRoleType.ADMIN)).thenReturn(3L);

        Long count = workspaceMemberService.countWorkspaceMembersWithRole(WORKSPACE_ID, WorkspaceAccountRoleType.ADMIN);

        assertThat(count).isEqualTo(3L);
    }

    @Test
    void should_transfer_ownership_and_make_old_owner_member() {
        WorkspaceMember oldOwner = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.OWNER);
        WorkspaceMember newOwner = buildMember(OTHER_ACCOUNT_ID, WorkspaceAccountRoleType.ADMIN);
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(oldOwner));
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(OTHER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(newOwner));

        workspaceMemberService.transferWorkspaceOwnership(WORKSPACE_ID, ACCOUNT_ID, OTHER_ACCOUNT_ID);

        assertThat(oldOwner.getRole()).isEqualTo(WorkspaceAccountRoleType.MEMBER);
        assertThat(newOwner.getRole()).isEqualTo(WorkspaceAccountRoleType.OWNER);
        verify(workspaceMemberRepository).saveAll(List.of(oldOwner, newOwner));
    }

    @Test
    void should_throw_exception_when_transfer_target_is_not_member() {
        WorkspaceMember oldOwner = buildMember(ACCOUNT_ID, WorkspaceAccountRoleType.OWNER);
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.of(oldOwner));
        when(workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(OTHER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceMemberService.transferWorkspaceOwnership(WORKSPACE_ID, ACCOUNT_ID, OTHER_ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        assertThat(oldOwner.getRole()).isEqualTo(WorkspaceAccountRoleType.OWNER);
    }

    private WorkspaceMember buildMember(String accountId, WorkspaceAccountRoleType role) {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        workspaceMember.setWorkspaceMemberId(WORKSPACE_MEMBER_ID);
        workspaceMember.setAccountId(accountId);
        workspaceMember.setWorkspaceId(WORKSPACE_ID);
        workspaceMember.setRole(role);
        return workspaceMember;
    }
}
