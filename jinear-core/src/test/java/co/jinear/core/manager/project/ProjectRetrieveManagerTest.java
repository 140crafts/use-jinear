package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.response.team.TeamListingResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectRetrieveManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;

    private ProjectRetrieveManager projectRetrieveManager;

    @BeforeEach
    void setUp() {
        projectRetrieveManager = new ProjectRetrieveManager(sessionInfoService, projectRetrieveService, workspaceValidator);
    }

    @Test
    void should_list_workspace_teams_by_account_workspace_role() {
        TeamDto teamDto = new TeamDto();
        List<TeamDto> teamDtoList = List.of(teamDto);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.listWorkspaceProjectsByAccountWorkspaceRole(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(teamDtoList);

        TeamListingResponse response = projectRetrieveManager.retrieveWorkspaceProjects(WORKSPACE_ID);

        assertThat(response.getTeamDtoList()).containsExactly(teamDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> projectRetrieveManager.retrieveWorkspaceProjects(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectRetrieveService);
    }
}
