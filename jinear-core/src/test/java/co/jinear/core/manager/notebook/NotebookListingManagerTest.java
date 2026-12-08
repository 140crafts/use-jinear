package co.jinear.core.manager.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.response.notebook.NotebookListingResponse;
import co.jinear.core.model.response.notebook.NotebookResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotebookListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final int PAGE = 1;

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;

    private NotebookListingManager notebookListingManager;

    @BeforeEach
    void setUp() {
        notebookListingManager = new NotebookListingManager(
                sessionInfoService,
                workspaceValidator,
                notebookAccessValidator,
                notebookRetrieveService
        );
    }

    @Test
    void should_retrieve_notebook_after_workspace_and_notebook_access_are_validated() {
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);

        NotebookResponse response = notebookListingManager.retrieve(NOTEBOOK_ID);

        assertThat(response.getNotebookDto()).isSameAs(notebookDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, notebookRetrieveService, workspaceValidator, notebookAccessValidator);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_retrieve() {
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notebookListingManager.retrieve(NOTEBOOK_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookAccessValidator);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access_on_retrieve() {
        NotebookDto notebookDto = buildNotebook();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> notebookListingManager.retrieve(NOTEBOOK_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_list_every_workspace_notebook_for_workspace_admin() {
        NotebookDto notebookDto = buildNotebook();
        Page<NotebookDto> notebookDtoPage = new PageImpl<>(List.of(notebookDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(notebookRetrieveService.retrieveWorkspaceNotebooks(WORKSPACE_ID, PAGE)).thenReturn(notebookDtoPage);

        NotebookListingResponse response = notebookListingManager.listWorkspaceNotebooks(WORKSPACE_ID, PAGE);

        assertThat(response.getNotebookDtoPageDto().getContent()).containsExactly(notebookDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, notebookRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookRetrieveService).retrieveWorkspaceNotebooks(WORKSPACE_ID, PAGE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_list_only_accessible_notebooks_for_workspace_member() {
        NotebookDto notebookDto = buildNotebook();
        Page<NotebookDto> notebookDtoPage = new PageImpl<>(List.of(notebookDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(notebookRetrieveService.retrieveAccessibleNotebooks(WORKSPACE_ID, ACCOUNT_ID, PAGE)).thenReturn(notebookDtoPage);

        NotebookListingResponse response = notebookListingManager.listWorkspaceNotebooks(WORKSPACE_ID, PAGE);

        assertThat(response.getNotebookDtoPageDto().getContent()).containsExactly(notebookDto);
        verify(notebookRetrieveService, never()).retrieveWorkspaceNotebooks(WORKSPACE_ID, PAGE);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_listing() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> notebookListingManager.listWorkspaceNotebooks(WORKSPACE_ID, PAGE))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookRetrieveService);
    }

    private NotebookDto buildNotebook() {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(NOTEBOOK_ID);
        notebookDto.setWorkspaceId(WORKSPACE_ID);
        return notebookDto;
    }
}
