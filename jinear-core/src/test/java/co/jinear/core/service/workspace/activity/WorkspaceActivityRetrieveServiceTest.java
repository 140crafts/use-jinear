package co.jinear.core.service.workspace.activity;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceActivityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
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
    private static final List<String> PROJECT_IDS = List.of("project-1", "project-2");
    private static final String TASK_ID = "task-1";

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
    void should_retrieve_latest_activity_of_projects_in_workspace() {
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        WorkspaceActivityDto workspaceActivityDto = new WorkspaceActivityDto();
        when(workspaceActivityRepository.findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_IDS)).thenReturn(Optional.of(workspaceActivity));
        when(workspaceActivityConverter.map(workspaceActivity)).thenReturn(workspaceActivityDto);

        WorkspaceActivityDto result = workspaceActivityRetrieveService.retrieveWorkspaceLatestActivity(WORKSPACE_ID, PROJECT_IDS);

        assertThat(result).isSameAs(workspaceActivityDto);
    }

    @Test
    void should_throw_exception_when_projects_have_no_activity() {
        when(workspaceActivityRepository.findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_IDS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceActivityRetrieveService.retrieveWorkspaceLatestActivity(WORKSPACE_ID, PROJECT_IDS))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_name_of_client_that_created_task() {
        SessionInfo sessionInfo = new SessionInfo();
        sessionInfo.setClientName("Claude");
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        workspaceActivity.setPerformedBySession(sessionInfo);
        when(workspaceActivityRepository.findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID, WorkspaceActivityType.TASK_INITIALIZED)).thenReturn(Optional.of(workspaceActivity));

        Optional<String> clientName = workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID);

        assertThat(clientName).contains("Claude");
    }

    @Test
    void should_retrieve_no_client_name_when_task_was_created_in_browser_session() {
        SessionInfo sessionInfo = new SessionInfo();
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        workspaceActivity.setPerformedBySession(sessionInfo);
        when(workspaceActivityRepository.findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID, WorkspaceActivityType.TASK_INITIALIZED)).thenReturn(Optional.of(workspaceActivity));

        Optional<String> clientName = workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID);

        assertThat(clientName).isEmpty();
    }

    @Test
    void should_retrieve_no_client_name_when_session_of_activity_is_unknown() {
        WorkspaceActivity workspaceActivity = new WorkspaceActivity();
        when(workspaceActivityRepository.findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID, WorkspaceActivityType.TASK_INITIALIZED)).thenReturn(Optional.of(workspaceActivity));

        Optional<String> clientName = workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID);

        assertThat(clientName).isEmpty();
    }

    @Test
    void should_retrieve_no_client_name_when_task_has_no_created_activity() {
        when(workspaceActivityRepository.findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID, WorkspaceActivityType.TASK_INITIALIZED)).thenReturn(Optional.empty());

        Optional<String> clientName = workspaceActivityRetrieveService.retrieveNameOfClientThatCreatedTask(TASK_ID);

        assertThat(clientName).isEmpty();
    }
}
