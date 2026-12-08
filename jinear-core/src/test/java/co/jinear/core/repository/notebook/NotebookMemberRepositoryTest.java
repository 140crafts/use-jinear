package co.jinear.core.repository.notebook;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.note.NotebookMember;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/notebook_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/notebook_jpa_revert.sql")
class NotebookMemberRepositoryTest extends BaseJpaTest {

    private static final String MEMBER_ACCOUNT_ID = "jpa-account-member";

    @Autowired
    private NotebookMemberRepository notebookMemberRepository;

    @Test
    void should_find_only_active_membership() {
        Optional<NotebookMember> active = notebookMemberRepository.findFirstByAccountIdAndNotebookIdAndPassiveIdIsNull(MEMBER_ACCOUNT_ID, "jpa-notebook-shared");
        Optional<NotebookMember> left = notebookMemberRepository.findFirstByAccountIdAndNotebookIdAndPassiveIdIsNull(MEMBER_ACCOUNT_ID, "jpa-notebook-shared-left");

        assertThat(active).map(NotebookMember::getNotebookMemberId).contains("jpa-notebook-member-shared");
        assertThat(left).isEmpty();
    }

    @Test
    void should_tell_whether_account_is_an_active_member() {
        boolean activeMember = notebookMemberRepository.existsByAccountIdAndNotebookIdAndPassiveIdIsNull(MEMBER_ACCOUNT_ID, "jpa-notebook-shared");
        boolean leftMember = notebookMemberRepository.existsByAccountIdAndNotebookIdAndPassiveIdIsNull(MEMBER_ACCOUNT_ID, "jpa-notebook-shared-left");

        assertThat(activeMember).isTrue();
        assertThat(leftMember).isFalse();
    }

    @Test
    void should_retrieve_active_memberships_of_account_in_workspace() {
        List<NotebookMember> memberships = notebookMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNull(MEMBER_ACCOUNT_ID, "jpa-workspace");

        assertThat(memberships)
                .extracting(NotebookMember::getNotebookMemberId)
                .containsExactly("jpa-notebook-member-shared");
    }

    @Test
    void should_retrieve_active_members_of_notebook() {
        Page<NotebookMember> members = notebookMemberRepository.findAllByNotebookIdAndPassiveIdIsNull("jpa-notebook-shared", PageRequest.of(0, 50));

        assertThat(members.getContent())
                .extracting(NotebookMember::getNotebookMemberId)
                .containsExactlyInAnyOrder("jpa-notebook-member-shared", "jpa-notebook-member-shared-other");
    }

    @Test
    void should_passivize_every_active_member_of_the_notebook_only() {
        notebookMemberRepository.removeAllMembers("jpa-notebook-shared", "jpa-passive-remove");

        NotebookMember member = testEntityManager.find(NotebookMember.class, "jpa-notebook-member-shared");
        NotebookMember otherMember = testEntityManager.find(NotebookMember.class, "jpa-notebook-member-shared-other");
        NotebookMember leftMember = testEntityManager.find(NotebookMember.class, "jpa-notebook-member-left");
        assertThat(member.getPassiveId()).isEqualTo("jpa-passive-remove");
        assertThat(otherMember.getPassiveId()).isEqualTo("jpa-passive-remove");
        assertThat(leftMember.getPassiveId()).isEqualTo("jpa-passive-left");
    }

    @Test
    void should_keep_an_earlier_passive_id_when_removing_all_members() {
        notebookMemberRepository.removeAllMembers("jpa-notebook-shared-left", "jpa-passive-remove");

        NotebookMember leftMember = testEntityManager.find(NotebookMember.class, "jpa-notebook-member-left");
        assertThat(leftMember.getPassiveId()).isEqualTo("jpa-passive-left");
    }
}
