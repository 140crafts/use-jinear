package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.response.project.ProjectListingPaginatedResponse;
import co.jinear.core.model.response.project.ProjectRetrieveResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectListingService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.ProjectTeamListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectQueryManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TeamMemberRetrieveService teamMemberRetrieveService;
    @Mock
    private ProjectTeamListingService projectTeamListingService;
    @Mock
    private ProjectListingService projectListingService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;

    private ProjectQueryManager projectQueryManager;

    @BeforeEach
    void setUp() {
        projectQueryManager = new ProjectQueryManager(
                sessionInfoService,
                workspaceValidator,
                teamMemberRetrieveService,
                projectTeamListingService,
                projectListingService,
                projectAccessValidator,
                projectRetrieveService
        );
    }

    @Test
    void should_list_archived_projects_after_the_admin_check() {
        ProjectDto projectDto = buildProject(Boolean.TRUE);
        Page<ProjectDto> projectsPage = new PageImpl<>(List.of(projectDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectListingService.retrieveArchivedWorkspaceProjects(WORKSPACE_ID, 0)).thenReturn(projectsPage);

        ProjectListingPaginatedResponse response = projectQueryManager.retrieveArchived(WORKSPACE_ID, 0);

        assertThat(response.getProjects().getContent()).containsExactly(projectDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, projectListingService);
        inOrder.verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectListingService).retrieveArchivedWorkspaceProjects(WORKSPACE_ID, 0);
    }

    @Test
    void should_not_list_archived_projects_without_admin_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> projectQueryManager.retrieveArchived(WORKSPACE_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verify(projectListingService, never()).retrieveArchivedWorkspaceProjects(anyString(), anyInt());
    }

    @Test
    void should_retrieve_an_active_project_without_the_admin_check() {
        ProjectDto projectDto = buildProject(Boolean.FALSE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);

        ProjectRetrieveResponse response = projectQueryManager.retrieve(PROJECT_ID);

        assertThat(response.getProjectDto()).isSameAs(projectDto);
        verify(projectAccessValidator).validateHasExplicitAccess(PROJECT_ID, ACCOUNT_ID);
        verifyNoInteractions(workspaceValidator);
    }

    @Test
    void should_retrieve_an_archived_project_for_a_workspace_admin() {
        ProjectDto projectDto = buildProject(Boolean.TRUE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);

        ProjectRetrieveResponse response = projectQueryManager.retrieve(PROJECT_ID);

        assertThat(response.getProjectDto()).isSameAs(projectDto);
        verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_refuse_an_archived_project_without_admin_access() {
        ProjectDto projectDto = buildProject(Boolean.TRUE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.retrieve(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> projectQueryManager.retrieve(PROJECT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    private ProjectDto buildProject(Boolean archived) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        projectDto.setArchived(archived);
        return projectDto;
    }
}
