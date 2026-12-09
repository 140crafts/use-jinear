package co.jinear.core.service.workspace.activity;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceActivityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.repository.WorkspaceActivityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class WorkspaceActivityRetrieveServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private WorkspaceActivityRepository workspaceActivityRepository;
    @Mock
    private WorkspaceActivityConverter workspaceActivityConverter;

    private WorkspaceActivityRetrieveService workspaceActivityRetrieveService;

    @BeforeEach
    void setUp() {
        workspaceActivityRetrieveService = new WorkspaceActivityRetrieveService(workspaceActivityRepository, workspaceActivityConverter);
    }

    @Test
    void should_retrieve_latest_activity_of_teams_in_workspace() {
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        WorkspaceActivityDto workspaceActivityDto = new WorkspaceActivityDto();
        when(workspaceActivityRepository.findFirstByWorkspaceIdAndTeamIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, TEAM_IDS)).thenReturn(Optional.of(workspaceActivity));
        when(workspaceActivityConverter.map(workspaceActivity)).thenReturn(workspaceActivityDto);

        WorkspaceActivityDto result = workspaceActivityRetrieveService.retrieveWorkspaceLatestActivity(WORKSPACE_ID, TEAM_IDS);

        assertThat(result).isSameAs(workspaceActivityDto);
    }

    @Test
    void should_throw_exception_when_teams_have_no_activity() {
        when(workspaceActivityRepository.findFirstByWorkspaceIdAndTeamIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, TEAM_IDS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceActivityRetrieveService.retrieveWorkspaceLatestActivity(WORKSPACE_ID, TEAM_IDS))
                .isInstanceOf(NotFoundException.class);
    }
}
