package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.workspace.WorkspaceTierService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

class WorkspaceTierManagerTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceTierService workspaceTierService;

    private WorkspaceTierManager workspaceTierManager;

    @BeforeEach
    void setUp() {
        workspaceTierManager = new WorkspaceTierManager(workspaceTierService);
    }

    @Test
    void should_update_workspace_tier() {
        BaseResponse response = workspaceTierManager.updateTier(WORKSPACE_ID, WorkspaceTier.PRO);

        assertThat(response).isNotNull();
        verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
    }

    @Test
    void should_throw_exception_when_workspace_is_not_found() {
        doThrow(new NotFoundException()).when(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.BASIC);

        assertThatThrownBy(() -> workspaceTierManager.updateTier(WORKSPACE_ID, WorkspaceTier.BASIC))
                .isInstanceOf(NotFoundException.class);
    }
}
