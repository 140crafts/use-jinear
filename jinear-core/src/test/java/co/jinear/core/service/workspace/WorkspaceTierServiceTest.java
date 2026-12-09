package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceTierServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceRepository workspaceRepository;

    private WorkspaceTierService workspaceTierService;

    @BeforeEach
    void setUp() {
        workspaceTierService = new WorkspaceTierService(workspaceRetrieveService, workspaceRepository);
    }

    @Test
    void should_save_new_tier() {
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setTier(WorkspaceTier.BASIC);
        when(workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID)).thenReturn(workspace);

        workspaceTierService.updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);

        ArgumentCaptor<Workspace> workspaceCaptor = ArgumentCaptor.forClass(Workspace.class);
        verify(workspaceRepository).save(workspaceCaptor.capture());
        assertThat(workspaceCaptor.getValue().getTier()).isEqualTo(WorkspaceTier.PRO);
    }

    @Test
    void should_throw_exception_when_workspace_is_not_found() {
        when(workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> workspaceTierService.updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceRepository);
    }
}
