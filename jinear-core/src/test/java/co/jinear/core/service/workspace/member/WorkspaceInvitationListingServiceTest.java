package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceInvitationDtoConverter;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationDto;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.model.enumtype.workspace.WorkspaceInvitationStatusType;
import co.jinear.core.repository.WorkspaceInvitationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceInvitationListingServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String EMAIL = "guest@jinear.test";

    @Mock
    private WorkspaceInvitationRepository workspaceInvitationRepository;
    @Mock
    private WorkspaceInvitationDtoConverter workspaceInvitationDtoConverter;

    private WorkspaceInvitationListingService workspaceInvitationListingService;

    @BeforeEach
    void setUp() {
        workspaceInvitationListingService = new WorkspaceInvitationListingService(workspaceInvitationRepository, workspaceInvitationDtoConverter);
    }

    @Test
    void should_list_waiting_invitations_oldest_first_in_pages_of_ten() {
        WorkspaceInvitation workspaceInvitation = new WorkspaceInvitation();
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        PageRequest pageRequest = PageRequest.of(2, 10);
        Page<WorkspaceInvitation> invitationPage = new PageImpl<>(List.of(workspaceInvitation), pageRequest, 21);
        when(workspaceInvitationRepository.findAllByWorkspaceIdAndStatusAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, pageRequest)).thenReturn(invitationPage);
        when(workspaceInvitationDtoConverter.convert(workspaceInvitation)).thenReturn(workspaceInvitationDto);

        Page<WorkspaceInvitationDto> result = workspaceInvitationListingService.retrieveActiveInvitations(WORKSPACE_ID, 2);

        assertThat(result.getContent()).containsExactly(workspaceInvitationDto);
        assertThat(result.getTotalElements()).isEqualTo(21);
    }

    @Test
    void should_count_waiting_invitations() {
        when(workspaceInvitationRepository.countAllByWorkspaceIdAndStatusAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER)).thenReturn(3L);

        Long count = workspaceInvitationListingService.workspaceActiveMemberInvitationCount(WORKSPACE_ID);

        assertThat(count).isEqualTo(3L);
    }

    @Test
    void should_report_active_invitation_when_waiting_invitation_for_email_exists() {
        WorkspaceInvitation workspaceInvitation = new WorkspaceInvitation();
        when(workspaceInvitationRepository.findFirstByWorkspaceIdAndStatusAndEmailAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, EMAIL)).thenReturn(Optional.of(workspaceInvitation));

        boolean exists = workspaceInvitationListingService.checkActiveInviteExists(WORKSPACE_ID, EMAIL);

        assertThat(exists).isTrue();
    }

    @Test
    void should_look_for_active_invitation_with_normalized_email_when_email_has_capital_letters_and_spaces() {
        WorkspaceInvitation workspaceInvitation = new WorkspaceInvitation();
        when(workspaceInvitationRepository.findFirstByWorkspaceIdAndStatusAndEmailAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, EMAIL)).thenReturn(Optional.of(workspaceInvitation));

        boolean exists = workspaceInvitationListingService.checkActiveInviteExists(WORKSPACE_ID, " Guest@Jinear.TEST ");

        assertThat(exists).isTrue();
    }

    @Test
    void should_report_no_active_invitation_when_none_waits_for_email() {
        when(workspaceInvitationRepository.findFirstByWorkspaceIdAndStatusAndEmailAndPassiveIdIsNull(WORKSPACE_ID, WorkspaceInvitationStatusType.WAITING_FOR_ANSWER, EMAIL)).thenReturn(Optional.empty());

        boolean exists = workspaceInvitationListingService.checkActiveInviteExists(WORKSPACE_ID, EMAIL);

        assertThat(exists).isFalse();
    }
}
