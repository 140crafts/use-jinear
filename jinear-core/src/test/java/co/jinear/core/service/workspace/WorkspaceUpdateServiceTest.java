package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.workspace.Workspace;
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

class WorkspaceUpdateServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceRepository workspaceRepository;

    private WorkspaceUpdateService workspaceUpdateService;

    @BeforeEach
    void setUp() {
        workspaceUpdateService = new WorkspaceUpdateService(workspaceRetrieveService, workspaceRepository);
    }

    @Test
    void should_save_new_title() {
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setTitle("Old");
        when(workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID)).thenReturn(workspace);

        workspaceUpdateService.updateWorkspaceTitle(WORKSPACE_ID, "New");

        ArgumentCaptor<Workspace> workspaceCaptor = ArgumentCaptor.forClass(Workspace.class);
        verify(workspaceRepository).save(workspaceCaptor.capture());
        Workspace savedWorkspace = workspaceCaptor.getValue();
        assertThat(savedWorkspace.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(savedWorkspace.getTitle()).isEqualTo("New");
    }

    @Test
    void should_throw_exception_when_workspace_is_not_found() {
        when(workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> workspaceUpdateService.updateWorkspaceTitle(WORKSPACE_ID, "New"))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(workspaceRepository);
    }
}
