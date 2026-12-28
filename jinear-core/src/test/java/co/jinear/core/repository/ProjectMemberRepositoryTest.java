package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/project_member_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/project_member_repository_revert.sql")
class ProjectMemberRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-tm-workspace-1";
    private static final String OTHER_WORKSPACE_ID = "jpa-tm-workspace-2";
    private static final String PROJECT_A = "jpa-tm-project-a";
    private static final String PROJECT_B = "jpa-tm-project-b";
    private static final String PROJECT_C = "jpa-tm-project-c";
    private static final String ZEYNEP = "jpa-tm-account-zeynep";
    private static final String ALI = "jpa-tm-account-ali";
    private static final String MERT = "jpa-tm-account-mert";
    private static final String AARON = "jpa-tm-account-aaron";

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Test
    void should_find_active_project_member_by_id() {
        Optional<ProjectMember> active = projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull("jpa-tm-membership-1");
        Optional<ProjectMember> removed = projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull("jpa-tm-membership-removed");

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_find_active_membership_by_account_and_project() {
        Optional<ProjectMember> active = projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(ZEYNEP, PROJECT_A);
        Optional<ProjectMember> removed = projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(AARON, PROJECT_A);
        Optional<ProjectMember> notMember = projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(ALI, PROJECT_A);

        assertThat(active).map(ProjectMember::getProjectMemberId).contains("jpa-tm-membership-4");
        assertThat(removed).isEmpty();
        assertThat(notMember).isEmpty();
    }

    @Test
    void should_find_active_membership_by_account_workspace_and_project() {
        Optional<ProjectMember> inWorkspace = projectMemberRepository.findByAccountIdAndWorkspaceIdAndProjectIdAndPassiveIdIsNull(MERT, WORKSPACE_ID, PROJECT_A);
        Optional<ProjectMember> inOtherWorkspace = projectMemberRepository.findByAccountIdAndWorkspaceIdAndProjectIdAndPassiveIdIsNull(MERT, OTHER_WORKSPACE_ID, PROJECT_A);

        assertThat(inWorkspace).map(ProjectMember::getProjectMemberId).contains("jpa-tm-membership-2");
        assertThat(inOtherWorkspace).isEmpty();
    }

    @Test
    void should_page_active_members_of_project_oldest_first() {
        Page<ProjectMember> firstPage = projectMemberRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(PROJECT_A, PageRequest.of(0, 1));
        Page<ProjectMember> secondPage = projectMemberRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(PROJECT_A, PageRequest.of(1, 1));

        assertThat(firstPage.getContent()).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-2");
        assertThat(secondPage.getContent()).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-4");
        assertThat(firstPage.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_list_memberships_of_account_in_workspace_without_removed_memberships_and_removed_projects() {
        List<ProjectMember> memberships = projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ZEYNEP, WORKSPACE_ID);

        assertThat(memberships).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-1", "jpa-tm-membership-4");
    }

    @Test
    void should_list_memberships_of_account_in_active_projects_of_workspace_without_archived_projects() {
        List<ProjectMember> membershipsInActiveProjects = projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullAndProject_ProjectStateOrderByCreatedDateAsc(ALI, WORKSPACE_ID, ProjectStateType.ACTIVE);
        List<ProjectMember> membershipsInAllProjects = projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ALI, WORKSPACE_ID);

        assertThat(membershipsInActiveProjects).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-3", "jpa-tm-membership-6");
        assertThat(membershipsInAllProjects).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-3", "jpa-tm-membership-6", "jpa-tm-membership-in-archived-project");
    }

    @Test
    void should_list_memberships_of_account_in_active_projects_of_workspace_without_removed_memberships_and_removed_projects() {
        List<ProjectMember> membershipsInActiveProjects = projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullAndProject_ProjectStateOrderByCreatedDateAsc(ZEYNEP, WORKSPACE_ID, ProjectStateType.ACTIVE);

        assertThat(membershipsInActiveProjects).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-1", "jpa-tm-membership-4");
    }

    @Test
    void should_count_active_memberships_of_account_in_project() {
        Long activeCount = projectMemberRepository.countAllByAccountIdAndProjectIdAndPassiveIdIsNull(ZEYNEP, PROJECT_A);
        Long removedCount = projectMemberRepository.countAllByAccountIdAndProjectIdAndPassiveIdIsNull(AARON, PROJECT_A);

        assertThat(activeCount).isEqualTo(1L);
        assertThat(removedCount).isZero();
    }

    @Test
    void should_count_active_memberships_of_given_accounts_in_project() {
        Long count = projectMemberRepository.countAllByAccountIdIsInAndProjectIdAndPassiveIdIsNull(List.of(ZEYNEP, MERT, AARON, ALI), PROJECT_A);

        assertThat(count).isEqualTo(2L);
    }

    @Test
    void should_count_active_memberships_of_account_in_project_with_role() {
        Long adminCount = projectMemberRepository.countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(ZEYNEP, PROJECT_A, ProjectMemberRoleType.ADMIN);
        Long memberCount = projectMemberRepository.countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(ZEYNEP, PROJECT_A, ProjectMemberRoleType.MEMBER);
        Long guestCount = projectMemberRepository.countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(ALI, PROJECT_C, ProjectMemberRoleType.GUEST);

        assertThat(adminCount).isEqualTo(1L);
        assertThat(memberCount).isZero();
        assertThat(guestCount).isEqualTo(1L);
    }

    @Test
    void should_list_memberships_of_account_in_workspace_and_given_projects() {
        List<ProjectMember> memberships = projectMemberRepository.findAllByWorkspaceIdAndAccountIdAndProjectIdInAndPassiveIdIsNull(WORKSPACE_ID, ALI, List.of(PROJECT_B, PROJECT_A));

        assertThat(memberships).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-3");
    }

    @Test
    void should_list_active_memberships_of_account_in_every_workspace() {
        List<ProjectMember> memberships = projectMemberRepository.findAllByAccountIdAndPassiveIdIsNull(MERT);

        assertThat(memberships).extracting(ProjectMember::getProjectMemberId)
                .containsExactlyInAnyOrder("jpa-tm-membership-2", "jpa-tm-membership-other-workspace");
    }

    @Test
    void should_list_active_memberships_of_account_in_active_projects_oldest_first() {
        List<ProjectMember> memberships = projectMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ZEYNEP);

        assertThat(memberships).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-1", "jpa-tm-membership-4");
    }

    @Test
    void should_list_active_members_of_project() {
        List<ProjectMember> members = projectMemberRepository.findAllByProjectIdAndPassiveIdIsNull(PROJECT_A);

        assertThat(members).extracting(ProjectMember::getProjectMemberId).containsExactlyInAnyOrder("jpa-tm-membership-2", "jpa-tm-membership-4");
    }

    @Test
    void should_list_active_members_of_workspace() {
        List<ProjectMember> members = projectMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNull(OTHER_WORKSPACE_ID);

        assertThat(members).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-other-workspace");
    }

    @Test
    void should_order_members_of_projects_by_project_and_then_username_without_removed_memberships() {
        Page<ProjectMember> membersOfProjects = projectMemberRepository.findAllInProjectsOfWorkspaceOrderedByProjectAndUsername(WORKSPACE_ID, List.of(PROJECT_A, PROJECT_B), PageRequest.of(0, 10));

        assertThat(membersOfProjects.getContent())
                .extracting(ProjectMember::getProjectMemberId)
                .containsExactly("jpa-tm-membership-2", "jpa-tm-membership-4", "jpa-tm-membership-3", "jpa-tm-membership-1");
        assertThat(membersOfProjects.getTotalElements()).isEqualTo(4);
    }

    @Test
    void should_keep_order_and_count_every_membership_on_a_partial_page() {
        Page<ProjectMember> firstPage = projectMemberRepository.findAllInProjectsOfWorkspaceOrderedByProjectAndUsername(WORKSPACE_ID, List.of(PROJECT_A, PROJECT_B), PageRequest.of(0, 2));

        assertThat(firstPage.getContent()).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-2", "jpa-tm-membership-4");
        assertThat(firstPage.getTotalElements()).isEqualTo(4);
    }

    @Test
    void should_leave_out_projects_not_asked_for_and_projects_of_other_workspaces() {
        Page<ProjectMember> onlyProjectC = projectMemberRepository.findAllInProjectsOfWorkspaceOrderedByProjectAndUsername(WORKSPACE_ID, List.of(PROJECT_C), PageRequest.of(0, 10));
        Page<ProjectMember> projectOfWorkspaceInOtherWorkspace = projectMemberRepository.findAllInProjectsOfWorkspaceOrderedByProjectAndUsername(OTHER_WORKSPACE_ID, List.of(PROJECT_A), PageRequest.of(0, 10));

        assertThat(onlyProjectC.getContent()).extracting(ProjectMember::getProjectMemberId).containsExactly("jpa-tm-membership-6");
        assertThat(projectOfWorkspaceInOtherWorkspace.getContent()).isEmpty();
    }
}
