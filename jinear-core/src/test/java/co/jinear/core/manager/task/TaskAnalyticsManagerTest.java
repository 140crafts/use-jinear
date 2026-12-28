package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskAnalyticNumbersDto;
import co.jinear.core.model.response.task.TaskNumbersResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskAnalyticsService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskAnalyticsManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private TaskAnalyticsService taskAnalyticsService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;

    private TaskAnalyticsManager taskAnalyticsManager;

    @BeforeEach
    void setUp() {
        taskAnalyticsManager = new TaskAnalyticsManager(
                taskAnalyticsService,
                sessionInfoService,
                workspaceValidator,
                projectAccessValidator
        );
    }

    @Test
    void should_retrieve_task_numbers_after_workspace_and_project_access_are_validated() {
        TaskAnalyticNumbersDto taskAnalyticNumbersDto = new TaskAnalyticNumbersDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskAnalyticsService.retrieveNumbers(eq(WORKSPACE_ID), eq(PROJECT_ID), any(ZonedDateTime.class))).thenReturn(taskAnalyticNumbersDto);

        TaskNumbersResponse response = taskAnalyticsManager.retrieveTaskNumbers(WORKSPACE_ID, PROJECT_ID);

        assertThat(response.getTaskAnalyticNumbersDto()).isSameAs(taskAnalyticNumbersDto);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, projectAccessValidator, taskAnalyticsService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(taskAnalyticsService).retrieveNumbers(eq(WORKSPACE_ID), eq(PROJECT_ID), any(ZonedDateTime.class));
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_refuse_task_numbers_when_account_is_not_in_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskAnalyticsManager.retrieveTaskNumbers(WORKSPACE_ID, PROJECT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectAccessValidator, taskAnalyticsService);
    }

    @Test
    void should_refuse_task_numbers_when_account_has_no_project_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskAnalyticsManager.retrieveTaskNumbers(WORKSPACE_ID, PROJECT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskAnalyticsService);
    }
}
