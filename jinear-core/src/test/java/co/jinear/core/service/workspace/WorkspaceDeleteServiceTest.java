package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.repository.WorkspaceRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.ProjectDeleteService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceDeleteServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private ProjectDeleteService projectDeleteService;
    @Mock
    private PassiveService passiveService;

    private WorkspaceDeleteService workspaceDeleteService;

    @BeforeEach
    void setUp() {
        workspaceDeleteService = new WorkspaceDeleteService(
                workspaceRepository,
                workspaceRetrieveService,
                workspaceMemberService,
                projectDeleteService,
                passiveService
        );
    }

    @Test
    void should_mark_workspace_passive_and_remove_memberships_and_projects_with_same_passive() {
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        when(workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID)).thenReturn(workspace);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        String passiveId = workspaceDeleteService.deleteWorkspace(WORKSPACE_ID, ACCOUNT_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        ArgumentCaptor<Workspace> workspaceCaptor = ArgumentCaptor.forClass(Workspace.class);
        InOrder inOrder = Mockito.inOrder(workspaceRepository, workspaceMemberService, projectDeleteService);
        inOrder.verify(workspaceRepository).save(workspaceCaptor.capture());
        inOrder.verify(workspaceMemberService).removeAllMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);
        inOrder.verify(projectDeleteService).deleteAllWorkspaceProjects(WORKSPACE_ID, PASSIVE_ID);
        assertThat(workspaceCaptor.getValue().getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_throw_exception_when_workspace_is_not_found() {
        when(workspaceRetrieveService.retrieveWorkspaceEntityWithId(WORKSPACE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> workspaceDeleteService.deleteWorkspace(WORKSPACE_ID, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService, workspaceRepository, workspaceMemberService, projectDeleteService);
    }
}
