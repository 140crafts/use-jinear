package co.jinear.core.manager.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notebook.NotebookInitializeRequestToVoConverter;
import co.jinear.core.converter.notebook.NotebookUpdateRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.request.notebook.NotebookInitializeRequest;
import co.jinear.core.model.request.notebook.NotebookUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.notebook.NotebookInitializeResponse;
import co.jinear.core.model.vo.notebook.NotebookInitializeVo;
import co.jinear.core.model.vo.notebook.NotebookUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.notebook.NotebookOperationService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotebookOperationManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private NotebookOperationService notebookOperationService;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NotebookInitializeRequestToVoConverter notebookInitializeRequestToVoConverter;
    @Mock
    private NotebookUpdateRequestToVoConverter notebookUpdateRequestToVoConverter;
    @Mock
    private PassiveService passiveService;

    private NotebookOperationManager notebookOperationManager;

    @BeforeEach
    void setUp() {
        notebookOperationManager = new NotebookOperationManager(
                sessionInfoService,
                workspaceValidator,
                notebookAccessValidator,
                notebookOperationService,
                notebookRetrieveService,
                notebookInitializeRequestToVoConverter,
                notebookUpdateRequestToVoConverter,
                passiveService
        );
    }

    @Test
    void should_initialize_notebook_owned_by_the_caller_after_workspace_access_is_validated() {
        NotebookInitializeRequest request = new NotebookInitializeRequest();
        NotebookInitializeVo notebookInitializeVo = new NotebookInitializeVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookInitializeRequestToVoConverter.convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(notebookInitializeVo);
        when(notebookOperationService.initialize(notebookInitializeVo)).thenReturn(NOTEBOOK_ID);

        NotebookInitializeResponse response = notebookOperationManager.initialize(request, WORKSPACE_ID);

        assertThat(response.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, notebookInitializeRequestToVoConverter, notebookOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookInitializeRequestToVoConverter).convert(request, WORKSPACE_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(notebookOperationService).initialize(notebookInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_initialize() {
        NotebookInitializeRequest request = new NotebookInitializeRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notebookOperationManager.initialize(request, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookInitializeRequestToVoConverter, notebookOperationService);
    }

    @Test
    void should_update_notebook_after_manage_access_is_validated() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook();
        NotebookUpdateVo notebookUpdateVo = new NotebookUpdateVo();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(notebookUpdateRequestToVoConverter.convert(request, ACCOUNT_ID, SESSION_ID)).thenReturn(notebookUpdateVo);

        BaseResponse response = notebookOperationManager.update(request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, notebookUpdateRequestToVoConverter, notebookOperationService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(notebookUpdateRequestToVoConverter).convert(request, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(notebookOperationService).update(notebookUpdateVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_manage_notebook_on_update() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> notebookOperationManager.update(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookUpdateRequestToVoConverter, notebookOperationService);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_update() {
        NotebookUpdateRequest request = new NotebookUpdateRequest();
        request.setNotebookId(NOTEBOOK_ID);
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notebookOperationManager.update(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookAccessValidator, notebookOperationService);
    }

    @Test
    void should_delete_notebook_and_assign_the_passive_to_the_caller() {
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(notebookOperationService.delete(NOTEBOOK_ID, ACCOUNT_ID, SESSION_ID)).thenReturn(PASSIVE_ID);

        BaseResponse response = notebookOperationManager.delete(NOTEBOOK_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator, notebookOperationService, passiveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(notebookOperationService).delete(NOTEBOOK_ID, ACCOUNT_ID, SESSION_ID);
        inOrder.verify(passiveService).assignOwnership(PASSIVE_ID, ACCOUNT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_manage_notebook_on_delete() {
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasManageAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> notebookOperationManager.delete(NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookOperationService, passiveService);
    }

    private NotebookDto buildNotebook() {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(NOTEBOOK_ID);
        notebookDto.setWorkspaceId(WORKSPACE_ID);
        return notebookDto;
    }
}
