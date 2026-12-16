package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.workspace.WorkspaceMember;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_member_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_member_repository_revert.sql")
class WorkspaceMemberRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-wm-workspace-1";
    private static final String OTHER_WORKSPACE_ID = "jpa-wm-workspace-2";
    private static final String OWNER_ACCOUNT = "jpa-wm-account-owner";
    private static final String ADMIN_FIRST_ACCOUNT = "jpa-wm-account-admin-first";
    private static final String MEMBER_ACCOUNT = "jpa-wm-account-member";
    private static final String REMOVED_ACCOUNT = "jpa-wm-account-removed";

    @Autowired
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Test
    void should_count_active_memberships_of_account_with_role() {
        Long ownerCount = workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleAndPassiveIdIsNull(OWNER_ACCOUNT, WORKSPACE_ID, WorkspaceAccountRoleType.OWNER);
        Long wrongRoleCount = workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleAndPassiveIdIsNull(ADMIN_FIRST_ACCOUNT, WORKSPACE_ID, WorkspaceAccountRoleType.OWNER);

        assertThat(ownerCount).isEqualTo(1L);
        assertThat(wrongRoleCount).isZero();
    }

    @Test
    void should_count_and_check_active_memberships_of_account_in_workspace() {
        Long activeCount = workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndPassiveIdIsNull(MEMBER_ACCOUNT, WORKSPACE_ID);
        Long removedCount = workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndPassiveIdIsNull(REMOVED_ACCOUNT, WORKSPACE_ID);
        boolean activeExists = workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(MEMBER_ACCOUNT, WORKSPACE_ID);
        boolean removedExists = workspaceMemberRepository.existsByAccountIdAndWorkspaceIdAndPassiveIdIsNull(REMOVED_ACCOUNT, WORKSPACE_ID);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(removedCount).isZero();
        assertThat(activeExists).isTrue();
        assertThat(removedExists).isFalse();
    }

    @Test
    void should_count_active_members_of_workspace() {
        Long count = workspaceMemberRepository.countAllByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID);
        Long memberCount = workspaceMemberRepository.countAllByWorkspaceIdAndRoleAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceAccountRoleType.MEMBER);
        Long adminCount = workspaceMemberRepository.countAllByWorkspaceIdAndRoleAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceAccountRoleType.ADMIN);

        assertThat(count).isEqualTo(4L);
        assertThat(memberCount).isEqualTo(1L);
        assertThat(adminCount).isEqualTo(2L);
    }

    @Test
    void should_find_oldest_active_member_with_role() {
        Optional<WorkspaceMember> oldestAdmin = workspaceMemberRepository.findFirstByWorkspaceIdAndRoleAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceAccountRoleType.ADMIN);
        Optional<WorkspaceMember> noGuest = workspaceMemberRepository.findFirstByWorkspaceIdAndRoleAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceAccountRoleType.GUEST);

        assertThat(oldestAdmin).map(WorkspaceMember::getWorkspaceMemberId).contains("jpa-wm-admin-first");
        assertThat(noGuest).isEmpty();
    }

    @Test
    void should_count_active_memberships_of_account_in_any_of_given_roles() {
        Long adminOrOwnerCount = workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(ADMIN_FIRST_ACCOUNT, WORKSPACE_ID, List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN));
        Long memberCount = workspaceMemberRepository.countAllByAccountIdAndWorkspaceIdAndRoleIsInAndPassiveIdIsNull(MEMBER_ACCOUNT, WORKSPACE_ID, List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN));

        assertThat(adminOrOwnerCount).isEqualTo(1L);
        assertThat(memberCount).isZero();
    }

    @Test
    void should_page_active_members_of_workspace_oldest_first() {
        Page<WorkspaceMember> page = workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, PageRequest.of(0, 2));

        assertThat(page.getContent()).extracting(WorkspaceMember::getWorkspaceMemberId).containsExactly("jpa-wm-owner", "jpa-wm-admin-first");
        assertThat(page.getTotalElements()).isEqualTo(4);
    }

    @Test
    void should_list_active_members_of_workspace_oldest_first() {
        List<WorkspaceMember> members = workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID);

        assertThat(members).extracting(WorkspaceMember::getWorkspaceMemberId)
                .containsExactly("jpa-wm-owner", "jpa-wm-admin-first", "jpa-wm-admin-second", "jpa-wm-member");
    }

    @Test
    void should_list_active_memberships_of_account_in_every_workspace() {
        List<WorkspaceMember> memberships = workspaceMemberRepository.findAllByAccountIdAndPassiveIdIsNull(MEMBER_ACCOUNT);

        assertThat(memberships).extracting(WorkspaceMember::getWorkspaceMemberId)
                .containsExactlyInAnyOrder("jpa-wm-member", "jpa-wm-member-other-workspace");
    }

    @Test
    void should_find_active_membership_by_account_and_workspace() {
        Optional<WorkspaceMember> inWorkspace = workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(MEMBER_ACCOUNT, OTHER_WORKSPACE_ID);
        Optional<WorkspaceMember> removed = workspaceMemberRepository.findByAccountIdAndWorkspaceIdAndPassiveIdIsNull(REMOVED_ACCOUNT, WORKSPACE_ID);

        assertThat(inWorkspace).map(WorkspaceMember::getWorkspaceMemberId).contains("jpa-wm-member-other-workspace");
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_active_membership_by_id_with_and_without_workspace() {
        Optional<WorkspaceMember> byIdAndWorkspace = workspaceMemberRepository.findByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull("jpa-wm-member", WORKSPACE_ID);
        Optional<WorkspaceMember> byIdInWrongWorkspace = workspaceMemberRepository.findByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull("jpa-wm-member", OTHER_WORKSPACE_ID);
        Optional<WorkspaceMember> byId = workspaceMemberRepository.findByWorkspaceMemberIdAndPassiveIdIsNull("jpa-wm-member");
        Optional<WorkspaceMember> removedById = workspaceMemberRepository.findByWorkspaceMemberIdAndPassiveIdIsNull("jpa-wm-admin-removed");

        assertThat(byIdAndWorkspace).isPresent();
        assertThat(byIdInWrongWorkspace).isEmpty();
        assertThat(byId).isPresent();
        assertThat(removedById).isEmpty();
    }

    @Test
    void should_count_active_members_of_workspace_among_given_accounts() {
        Long count = workspaceMemberRepository.countAllByWorkspaceIdAndAccountIdIsInAndPassiveIdIsNull(WORKSPACE_ID, Set.of(OWNER_ACCOUNT, ADMIN_FIRST_ACCOUNT, REMOVED_ACCOUNT));

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_tell_whether_active_membership_id_belongs_to_workspace() {
        boolean inWorkspace = workspaceMemberRepository.existsByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull("jpa-wm-member", WORKSPACE_ID);
        boolean inOtherWorkspace = workspaceMemberRepository.existsByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull("jpa-wm-member", OTHER_WORKSPACE_ID);
        boolean removed = workspaceMemberRepository.existsByWorkspaceMemberIdAndWorkspaceIdAndPassiveIdIsNull("jpa-wm-admin-removed", WORKSPACE_ID);

        assertThat(inWorkspace).isTrue();
        assertThat(inOtherWorkspace).isFalse();
        assertThat(removed).isFalse();
    }
}
