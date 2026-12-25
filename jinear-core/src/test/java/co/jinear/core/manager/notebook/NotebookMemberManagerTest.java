package co.jinear.core.manager.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.dto.notebook.NotebookMemberDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notebook.NotebookMemberPaginatedResponse;
import co.jinear.core.model.vo.notebook.AddNotebookMemberVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.notebook.NotebookMemberOperationService;
import co.jinear.core.service.note.notebook.NotebookMemberRetrieveService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotebookMemberManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String NEW_MEMBER_ACCOUNT_ID = "account-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final int PAGE = 0;

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NotebookMemberRetrieveService notebookMemberRetrieveService;
    @Mock
    private NotebookMemberOperationService notebookMemberOperationService;
    @Mock
    private PassiveService passiveService;

    private NotebookMemberManager notebookMemberManager;

    @BeforeEach
    void setUp() {
        notebookMemberManager = new NotebookMemberManager(
                sessionInfoService,
                workspaceValidator,
                notebookAccessValidator,
                notebookRetrieveService,
                notebookMemberRetrieveService,
                notebookMemberOperationService,
                passiveService
        );
    }

    @Test
    void should_list_members_after_workspace_and_notebook_access_are_validated() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        NotebookMemberDto notebookMemberDto = new NotebookMemberDto();
        Page<NotebookMemberDto> notebookMemberDtoPage = new PageImpl<>(List.of(notebookMemberDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(notebookMemberRetrieveService.retrieveNotebookMembers(NOTEBOOK_ID, PAGE)).thenReturn(notebookMemberDtoPage);

        NotebookMemberPaginatedResponse response = notebookMemberManager.listMembers(NOTEBOOK_ID, PAGE);

        assertThat(response.getNotebookMemberDtoPageDto().getContent()).containsExactly(notebookMemberDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, notebookMemberRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(notebookMemberRetrieveService).retrieveNotebookMembers(NOTEBOOK_ID, PAGE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_member_listing() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notebookMemberManager.listMembers(NOTEBOOK_ID, PAGE))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookAccessValidator, notebookMemberRetrieveService);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_member_listing() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> notebookMemberManager.listMembers(NOTEBOOK_ID, PAGE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookMemberRetrieveService);
    }

    @Test
    void should_add_workspace_member_to_shared_notebook() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        BaseResponse response = notebookMemberManager.addMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<AddNotebookMemberVo> addNotebookMemberVoCaptor = ArgumentCaptor.forClass(AddNotebookMemberVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, notebookMemberOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(workspaceValidator).validateAllHasAccess(List.of(NEW_MEMBER_ACCOUNT_ID), WORKSPACE_ID);
        inOrder.verify(notebookMemberOperationService).addNotebookMember(addNotebookMemberVoCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        AddNotebookMemberVo addNotebookMemberVo = addNotebookMemberVoCaptor.getValue();
        assertThat(addNotebookMemberVo.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        assertThat(addNotebookMemberVo.getAccountId()).isEqualTo(NEW_MEMBER_ACCOUNT_ID);
        assertThat(addNotebookMemberVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(addNotebookMemberVo.getPerformedBy()).isEqualTo(ACCOUNT_ID);
        assertThat(addNotebookMemberVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_throw_exception_when_account_can_not_manage_notebook_on_add() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> notebookMemberManager.addMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookMemberOperationService);
    }

    @Test
    void should_throw_exception_when_notebook_is_not_shared_on_add() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        assertThatThrownBy(() -> notebookMemberManager.addMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(notebookMemberOperationService);
    }

    @Test
    void should_throw_exception_when_notebook_visibility_is_missing_on_add() {
        NotebookDto notebookDto = buildNotebook(null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        assertThatThrownBy(() -> notebookMemberManager.addMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(notebookMemberOperationService);
    }

    @Test
    void should_throw_exception_when_new_member_is_not_in_notebook_workspace() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateAllHasAccess(List.of(NEW_MEMBER_ACCOUNT_ID), WORKSPACE_ID);

        assertThatThrownBy(() -> notebookMemberManager.addMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookMemberOperationService);
    }

    @Test
    void should_remove_member_with_a_user_action_passive() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = notebookMemberManager.removeMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, passiveService, notebookMemberOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(passiveService).createUserActionPassive(ACCOUNT_ID);
        inOrder.verify(notebookMemberOperationService).removeNotebookMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_manage_notebook_on_remove() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> notebookMemberManager.removeMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService, notebookMemberOperationService);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_remove() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notebookMemberManager.removeMember(NOTEBOOK_ID, NEW_MEMBER_ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookAccessValidator, passiveService, notebookMemberOperationService);
    }

    private NotebookDto buildNotebook(NotebookVisibilityType visibility) {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(NOTEBOOK_ID);
        notebookDto.setWorkspaceId(WORKSPACE_ID);
        notebookDto.setOwnerId(ACCOUNT_ID);
        notebookDto.setVisibility(visibility);
        return notebookDto;
    }
}
