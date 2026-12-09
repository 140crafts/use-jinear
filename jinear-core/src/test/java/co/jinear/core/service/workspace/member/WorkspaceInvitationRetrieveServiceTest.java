package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceInvitationDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.WorkspaceInvitationDto;
import co.jinear.core.model.entity.workspace.WorkspaceInvitation;
import co.jinear.core.repository.WorkspaceInvitationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class WorkspaceInvitationRetrieveServiceTest extends BaseTest {

    private static final String INVITATION_ID = "invitation-1";

    @Mock
    private WorkspaceInvitationRepository workspaceInvitationRepository;
    @Mock
    private WorkspaceInvitationDtoConverter workspaceInvitationDtoConverter;

    private WorkspaceInvitationRetrieveService workspaceInvitationRetrieveService;

    @BeforeEach
    void setUp() {
        workspaceInvitationRetrieveService = new WorkspaceInvitationRetrieveService(workspaceInvitationRepository, workspaceInvitationDtoConverter);
    }

    @Test
    void should_retrieve_active_invitation() {
        WorkspaceInvitation workspaceInvitation = new WorkspaceInvitation();
        WorkspaceInvitationDto workspaceInvitationDto = new WorkspaceInvitationDto();
        when(workspaceInvitationRepository.findByWorkspaceInvitationIdAndPassiveIdIsNull(INVITATION_ID)).thenReturn(Optional.of(workspaceInvitation));
        when(workspaceInvitationDtoConverter.convert(workspaceInvitation)).thenReturn(workspaceInvitationDto);

        WorkspaceInvitationDto result = workspaceInvitationRetrieveService.retrieve(INVITATION_ID);

        assertThat(result).isSameAs(workspaceInvitationDto);
    }

    @Test
    void should_throw_exception_when_invitation_is_not_found() {
        when(workspaceInvitationRepository.findByWorkspaceInvitationIdAndPassiveIdIsNull(INVITATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceInvitationRetrieveService.retrieve(INVITATION_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_invitation_entity() {
        WorkspaceInvitation workspaceInvitation = new WorkspaceInvitation();
        when(workspaceInvitationRepository.findByWorkspaceInvitationIdAndPassiveIdIsNull(INVITATION_ID)).thenReturn(Optional.of(workspaceInvitation));

        WorkspaceInvitation result = workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID);

        assertThat(result).isSameAs(workspaceInvitation);
    }

    @Test
    void should_throw_exception_when_invitation_entity_is_not_found() {
        when(workspaceInvitationRepository.findByWorkspaceInvitationIdAndPassiveIdIsNull(INVITATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceInvitationRetrieveService.retrieveEntity(INVITATION_ID))
                .isInstanceOf(NotFoundException.class);
    }
}
