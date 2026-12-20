package co.jinear.core.service.note.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.note.NotebookMember;
import co.jinear.core.model.vo.notebook.AddNotebookMemberVo;
import co.jinear.core.repository.notebook.NotebookMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotebookMemberOperationServiceTest extends BaseTest {

    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String PERFORMED_BY_ACCOUNT_ID = "account-manager";
    private static final String PERFORMED_BY_SESSION_ID = "session-manager";

    @Mock
    private NotebookMemberRepository notebookMemberRepository;
    @Mock
    private NotebookMemberRetrieveService notebookMemberRetrieveService;
    @Mock
    private NotebookActivityService notebookActivityService;

    private NotebookMemberOperationService notebookMemberOperationService;

    @BeforeEach
    void setUp() {
        notebookMemberOperationService = new NotebookMemberOperationService(
                notebookMemberRepository,
                notebookMemberRetrieveService,
                notebookActivityService
        );
    }

    @Test
    void should_save_new_notebook_member() {
        AddNotebookMemberVo addNotebookMemberVo = buildAddVo();
        when(notebookMemberRetrieveService.isNotebookMember(ACCOUNT_ID, NOTEBOOK_ID)).thenReturn(false);

        notebookMemberOperationService.addNotebookMember(addNotebookMemberVo);

        ArgumentCaptor<NotebookMember> notebookMemberCaptor = ArgumentCaptor.forClass(NotebookMember.class);
        verify(notebookMemberRepository).save(notebookMemberCaptor.capture());
        NotebookMember notebookMember = notebookMemberCaptor.getValue();
        assertThat(notebookMember.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        assertThat(notebookMember.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(notebookMember.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(notebookMember.getPassiveId()).isNull();
        verify(notebookActivityService).initializeNotebookMemberAddedActivity(PERFORMED_BY_ACCOUNT_ID, PERFORMED_BY_SESSION_ID, WORKSPACE_ID, NOTEBOOK_ID, ACCOUNT_ID);
    }

    @Test
    void should_not_add_a_second_membership_when_account_is_already_a_member() {
        AddNotebookMemberVo addNotebookMemberVo = buildAddVo();
        when(notebookMemberRetrieveService.isNotebookMember(ACCOUNT_ID, NOTEBOOK_ID)).thenReturn(true);

        notebookMemberOperationService.addNotebookMember(addNotebookMemberVo);

        verifyNoInteractions(notebookMemberRepository, notebookActivityService);
    }

    @Test
    void should_passivize_the_membership_of_the_account() {
        NotebookMember notebookMember = new NotebookMember();
        notebookMember.setWorkspaceId(WORKSPACE_ID);
        when(notebookMemberRetrieveService.retrieveEntity(ACCOUNT_ID, NOTEBOOK_ID)).thenReturn(notebookMember);

        notebookMemberOperationService.removeNotebookMember(NOTEBOOK_ID, ACCOUNT_ID, PASSIVE_ID, PERFORMED_BY_ACCOUNT_ID, PERFORMED_BY_SESSION_ID);

        assertThat(notebookMember.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(notebookMemberRepository).save(notebookMember);
        verify(notebookActivityService).initializeNotebookMemberRemovedActivity(PERFORMED_BY_ACCOUNT_ID, PERFORMED_BY_SESSION_ID, WORKSPACE_ID, NOTEBOOK_ID, ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_removed_account_is_not_a_member() {
        when(notebookMemberRetrieveService.retrieveEntity(ACCOUNT_ID, NOTEBOOK_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> notebookMemberOperationService.removeNotebookMember(NOTEBOOK_ID, ACCOUNT_ID, PASSIVE_ID, PERFORMED_BY_ACCOUNT_ID, PERFORMED_BY_SESSION_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(notebookMemberRepository, notebookActivityService);
    }

    @Test
    void should_passivize_every_membership_of_the_notebook() {
        notebookMemberOperationService.removeAllMembers(NOTEBOOK_ID, PASSIVE_ID);

        verify(notebookMemberRepository).removeAllMembers(NOTEBOOK_ID, PASSIVE_ID);
    }

    private AddNotebookMemberVo buildAddVo() {
        AddNotebookMemberVo addNotebookMemberVo = new AddNotebookMemberVo();
        addNotebookMemberVo.setNotebookId(NOTEBOOK_ID);
        addNotebookMemberVo.setAccountId(ACCOUNT_ID);
        addNotebookMemberVo.setWorkspaceId(WORKSPACE_ID);
        addNotebookMemberVo.setPerformedBy(PERFORMED_BY_ACCOUNT_ID);
        addNotebookMemberVo.setPerformedBySessionId(PERFORMED_BY_SESSION_ID);
        return addNotebookMemberVo;
    }
}
