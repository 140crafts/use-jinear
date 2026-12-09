package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_invitation_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_invitation_repository_revert.sql")
class WorkspaceInvitationRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-wi-workspace-1";

    @Autowired
    private WorkspaceInvitationRepository workspaceInvitationRepository;

    @Test
    void should_find_active_invitation_by_id() {
        Optional<WorkspaceInvitation> active = workspaceInvitationRepository.findByWorkspaceInvitationIdAndPassiveIdIsNull("jpa-wi-first");
        Optional<WorkspaceInvitation> removed = workspaceInvitationRepository.findByWorkspaceInvitationIdAndPassiveIdIsNull("jpa-wi-removed");

        assertThat(active).isPresent();
        assertThat(removed).isEmpty();
    }

    @Test
    void should_page_active_invitations_of_workspace_with_status_oldest_first() {
        Page<WorkspaceInvitation> firstPage = workspaceInvitationRepository.findAllByWorkspaceIdAndStatusAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, PageRequest.of(0, 1));
        Page<WorkspaceInvitation> secondPage = workspaceInvitationRepository.findAllByWorkspaceIdAndStatusAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, PageRequest.of(1, 1));
        Page<WorkspaceInvitation> accepted = workspaceInvitationRepository.findAllByWorkspaceIdAndStatusAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceInvitationStatusType.ACCEPTED, PageRequest.of(0, 10));

        assertThat(firstPage.getContent()).extracting(WorkspaceInvitation::getWorkspaceInvitationId).containsExactly("jpa-wi-first");
        assertThat(secondPage.getContent()).extracting(WorkspaceInvitation::getWorkspaceInvitationId).containsExactly("jpa-wi-second");
        assertThat(firstPage.getTotalElements()).isEqualTo(2);
        assertThat(accepted.getContent()).extracting(WorkspaceInvitation::getWorkspaceInvitationId).containsExactly("jpa-wi-accepted");
    }

    @Test
    void should_count_active_invitations_of_workspace_with_status() {
        Long waitingCount = workspaceInvitationRepository.countAllByWorkspaceIdAndStatusAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER);
        Long declinedCount = workspaceInvitationRepository.countAllByWorkspaceIdAndStatusAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.DECLINED);

        assertThat(waitingCount).isEqualTo(2L);
        assertThat(declinedCount).isZero();
    }

    @Test
    void should_find_first_active_invitation_by_workspace_status_and_email() {
        Optional<WorkspaceInvitation> invitation = workspaceInvitationRepository.findFirstByWorkspaceIdAndStatusAndEmailAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, "a@jpa.test");
        Optional<WorkspaceInvitation> otherStatus = workspaceInvitationRepository.findFirstByWorkspaceIdAndStatusAndEmailAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.ACCEPTED, "a@jpa.test");
        Optional<WorkspaceInvitation> removed = workspaceInvitationRepository.findFirstByWorkspaceIdAndStatusAndEmailAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, "d@jpa.test");

        assertThat(invitation).map(WorkspaceInvitation::getWorkspaceInvitationId).contains("jpa-wi-first");
        assertThat(otherStatus).isEmpty();
        assertThat(removed).isEmpty();
    }
}
