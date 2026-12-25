package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.workflow.GroupedProjectWorkflowStatusListDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.project.InitializeProjectWorkflowStatusRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusActivityService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectWorkflowStatusManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
    private static final String STATUS_ID = "status-1";
    private static final String REPLACE_WITH_STATUS_ID = "status-2";
    private static final String ICON_COLOR = "2863d9";
    private static final String INVALID_ICON_COLOR = "blue";
    private static final String INVALID_COLOR_MESSAGE_KEY = "common.error.invalid-color";

    @Mock
    private ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    @Mock
    private ProjectWorkflowStatusService projectWorkflowStatusService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ColorValidator colorValidator;
    @Mock
    private ProjectWorkflowStatusActivityService projectWorkflowStatusActivityService;

    private ProjectWorkflowStatusManager projectWorkflowStatusManager;

    @BeforeEach
    void setUp() {
        projectWorkflowStatusManager = new ProjectWorkflowStatusManager(
                projectWorkflowStatusRetrieveService,
                projectWorkflowStatusService,
                projectRetrieveService,
                sessionInfoService,
                projectAccessValidator,
                colorValidator,
                projectWorkflowStatusActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_retrieve_grouped_statuses_after_project_access_check() {
        GroupedProjectWorkflowStatusListDto groupedProjectWorkflowStatusListDto = new GroupedProjectWorkflowStatusListDto();
        when(projectWorkflowStatusRetrieveService.retrieveAllGrouped(PROJECT_ID)).thenReturn(groupedProjectWorkflowStatusListDto);

        ProjectWorkflowStatusListingResponse response = projectWorkflowStatusManager.retrieveAllFromProject(PROJECT_ID);

        assertThat(response.getGroupedProjectWorkflowStatusListDto()).isSameAs(groupedProjectWorkflowStatusListDto);
        verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_statuses_without_project_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectWorkflowStatusManager.retrieveAllFromProject(PROJECT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusRetrieveService);
    }

    @Test
    void should_initialize_status_in_project_and_workspace_of_project_and_initialize_activity() {
        InitializeProjectWorkflowStatusRequest request = new InitializeProjectWorkflowStatusRequest();
        request.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        request.setName("QA");
        ProjectDto projectDto = buildProject();
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectWorkflowStatusService.initializeProjectWorkflowStatus(any(InitializeProjectWorkflowStatusVo.class))).thenReturn(projectWorkflowStatusDto);

        BaseResponse response = projectWorkflowStatusManager.initializeProjectWorkflowStatus(PROJECT_ID, request);

        assertThat(response).isNotNull();
        ArgumentCaptor<InitializeProjectWorkflowStatusVo> voCaptor = ArgumentCaptor.forClass(InitializeProjectWorkflowStatusVo.class);
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectWorkflowStatusService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectWorkflowStatusService).initializeProjectWorkflowStatus(voCaptor.capture());
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = voCaptor.getValue();
        assertThat(initializeProjectWorkflowStatusVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(initializeProjectWorkflowStatusVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeProjectWorkflowStatusVo.getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.STARTED);
        assertThat(initializeProjectWorkflowStatusVo.getName()).isEqualTo("QA");
        verify(projectWorkflowStatusActivityService).initializeProjectWorkflowStatusInitializedActivity(ACCOUNT_ID, SESSION_ID, projectWorkflowStatusDto);
    }

    @Test
    void should_throw_exception_when_initializing_status_without_project_admin_access() {
        InitializeProjectWorkflowStatusRequest request = new InitializeProjectWorkflowStatusRequest();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectWorkflowStatusManager.initializeProjectWorkflowStatus(PROJECT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectRetrieveService, projectWorkflowStatusService, projectWorkflowStatusActivityService);
    }

    @Test
    void should_remove_status_of_given_project_and_initialize_activity() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);

        BaseResponse response = projectWorkflowStatusManager.removeProjectWorkflowStatus(PROJECT_ID, STATUS_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectWorkflowStatusService, projectWorkflowStatusActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectWorkflowStatusService).removeProjectWorkflowStatus(STATUS_ID, ACCOUNT_ID);
        inOrder.verify(projectWorkflowStatusActivityService).initializeProjectWorkflowStatusRemovedActivity(ACCOUNT_ID, SESSION_ID, projectWorkflowStatusDto);
    }

    @Test
    void should_compare_project_ids_ignoring_case_when_removing_status() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus("PROJECT-1");
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);

        projectWorkflowStatusManager.removeProjectWorkflowStatus(PROJECT_ID, STATUS_ID);

        verify(projectWorkflowStatusService).removeProjectWorkflowStatus(STATUS_ID, ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_removing_status_of_another_project() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(OTHER_PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);

        assertThatThrownBy(() -> projectWorkflowStatusManager.removeProjectWorkflowStatus(PROJECT_ID, STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusService, projectWorkflowStatusActivityService);
    }

    @Test
    void should_throw_exception_when_removing_status_without_project_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectWorkflowStatusManager.removeProjectWorkflowStatus(PROJECT_ID, STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusRetrieveService, projectWorkflowStatusService);
    }

    @Test
    void should_change_name_of_status_of_given_project_and_initialize_activity() {
        ProjectWorkflowStatusNameChangeRequest request = new ProjectWorkflowStatusNameChangeRequest();
        request.setName("Doing");
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);
        when(projectWorkflowStatusService.changeProjectWorkflowStatusName(STATUS_ID, "Doing")).thenReturn(projectWorkflowStatusDtoAfterChange);

        BaseResponse response = projectWorkflowStatusManager.changeProjectWorkflowStatusName(PROJECT_ID, STATUS_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectWorkflowStatusService, projectWorkflowStatusActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectWorkflowStatusService).changeProjectWorkflowStatusName(STATUS_ID, "Doing");
        inOrder.verify(projectWorkflowStatusActivityService).initializeProjectWorkflowStatusNameChangedActivity(ACCOUNT_ID, SESSION_ID, projectWorkflowStatusDto, projectWorkflowStatusDtoAfterChange);
    }

    @Test
    void should_throw_exception_when_changing_name_of_status_of_another_project() {
        ProjectWorkflowStatusNameChangeRequest request = new ProjectWorkflowStatusNameChangeRequest();
        request.setName("Doing");
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(OTHER_PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);

        assertThatThrownBy(() -> projectWorkflowStatusManager.changeProjectWorkflowStatusName(PROJECT_ID, STATUS_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusService);
    }

    @Test
    void should_change_icon_and_icon_color_of_status_of_given_project_and_initialize_activities() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = buildStatus(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);
        when(projectWorkflowStatusService.changeProjectWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, ICON_COLOR)).thenReturn(projectWorkflowStatusDtoAfterChange);

        BaseResponse response = projectWorkflowStatusManager.changeProjectWorkflowStatusIconAndIconColor(PROJECT_ID, STATUS_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, colorValidator, projectWorkflowStatusService, projectWorkflowStatusActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(colorValidator).validateHexColorIfPresent(ICON_COLOR);
        inOrder.verify(projectWorkflowStatusService).changeProjectWorkflowStatusIconAndIconColor(STATUS_ID, AppIconEnumType.ROCKET, ICON_COLOR);
        inOrder.verify(projectWorkflowStatusActivityService).initializeProjectWorkflowStatusIconAndIconColorChangedActivities(ACCOUNT_ID, SESSION_ID, projectWorkflowStatusDto, projectWorkflowStatusDtoAfterChange);
    }

    @Test
    void should_throw_exception_when_changing_icon_and_icon_color_of_status_of_another_project() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(OTHER_PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);

        assertThatThrownBy(() -> projectWorkflowStatusManager.changeProjectWorkflowStatusIconAndIconColor(PROJECT_ID, STATUS_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusService);
    }

    @Test
    void should_throw_exception_when_changing_icon_and_icon_color_without_project_admin_access() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, ICON_COLOR);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectWorkflowStatusManager.changeProjectWorkflowStatusIconAndIconColor(PROJECT_ID, STATUS_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusRetrieveService, projectWorkflowStatusService);
    }

    @Test
    void should_throw_exception_when_changing_icon_color_to_an_invalid_color() {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = buildIconAndIconColorChangeRequest(AppIconEnumType.ROCKET, INVALID_ICON_COLOR);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);
        doThrow(new BusinessException(INVALID_COLOR_MESSAGE_KEY)).when(colorValidator).validateHexColorIfPresent(INVALID_ICON_COLOR);

        assertThatThrownBy(() -> projectWorkflowStatusManager.changeProjectWorkflowStatusIconAndIconColor(PROJECT_ID, STATUS_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectWorkflowStatusService);
    }

    @Test
    void should_change_order_of_two_statuses_of_given_project_and_initialize_activity() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        projectWorkflowStatusDto.setWorkspaceId(WORKSPACE_ID);
        projectWorkflowStatusDto.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        ProjectWorkflowStatusDto replaceWithProjectWorkflowStatusDto = buildStatus(PROJECT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);
        when(projectWorkflowStatusRetrieveService.retrieve(REPLACE_WITH_STATUS_ID)).thenReturn(replaceWithProjectWorkflowStatusDto);

        BaseResponse response = projectWorkflowStatusManager.changeOrder(PROJECT_ID, STATUS_ID, REPLACE_WITH_STATUS_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectWorkflowStatusService, projectWorkflowStatusActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectWorkflowStatusService).changeProjectWorkflowStatusOrder(STATUS_ID, REPLACE_WITH_STATUS_ID);
        inOrder.verify(projectWorkflowStatusActivityService).initializeProjectWorkflowStatusOrderChangedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED);
    }

    @Test
    void should_throw_exception_when_changing_order_with_status_of_another_project() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(PROJECT_ID);
        ProjectWorkflowStatusDto replaceWithProjectWorkflowStatusDto = buildStatus(OTHER_PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);
        when(projectWorkflowStatusRetrieveService.retrieve(REPLACE_WITH_STATUS_ID)).thenReturn(replaceWithProjectWorkflowStatusDto);

        assertThatThrownBy(() -> projectWorkflowStatusManager.changeOrder(PROJECT_ID, STATUS_ID, REPLACE_WITH_STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusService);
    }

    @Test
    void should_throw_exception_when_changing_order_of_two_statuses_of_another_project() {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = buildStatus(OTHER_PROJECT_ID);
        ProjectWorkflowStatusDto replaceWithProjectWorkflowStatusDto = buildStatus(OTHER_PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(projectWorkflowStatusDto);
        when(projectWorkflowStatusRetrieveService.retrieve(REPLACE_WITH_STATUS_ID)).thenReturn(replaceWithProjectWorkflowStatusDto);

        assertThatThrownBy(() -> projectWorkflowStatusManager.changeOrder(PROJECT_ID, STATUS_ID, REPLACE_WITH_STATUS_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectWorkflowStatusService);
    }

    @Test
    void should_reorder_statuses_in_project_of_given_project_id_and_initialize_activity() {
        List<String> orderedStatusIds = List.of(REPLACE_WITH_STATUS_ID, STATUS_ID);
        ProjectWorkflowStatusReorderRequest request = new ProjectWorkflowStatusReorderRequest();
        request.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        request.setOrderedProjectWorkflowStatusIds(orderedStatusIds);
        ProjectDto projectDto = buildProject();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);

        BaseResponse response = projectWorkflowStatusManager.reorder(PROJECT_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, projectWorkflowStatusService, projectWorkflowStatusActivityService);
        inOrder.verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(projectWorkflowStatusService).reorderProjectWorkflowStatuses(WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED, orderedStatusIds);
        inOrder.verify(projectWorkflowStatusActivityService).initializeProjectWorkflowStatusOrderChangedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, PROJECT_ID, ProjectWorkflowStateGroup.STARTED);
    }

    @Test
    void should_throw_exception_when_reordering_without_project_admin_access() {
        ProjectWorkflowStatusReorderRequest request = new ProjectWorkflowStatusReorderRequest();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectWorkflowStatusManager.reorder(PROJECT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectRetrieveService, projectWorkflowStatusService);
    }

    private ProjectDto buildProject() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        return projectDto;
    }

    private ProjectWorkflowStatusIconAndIconColorChangeRequest buildIconAndIconColorChangeRequest(AppIconEnumType icon, String iconColor) {
        ProjectWorkflowStatusIconAndIconColorChangeRequest request = new ProjectWorkflowStatusIconAndIconColorChangeRequest();
        request.setIcon(icon);
        request.setIconColor(iconColor);
        return request;
    }

    private ProjectWorkflowStatusDto buildStatus(String projectId) {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = new ProjectWorkflowStatusDto();
        projectWorkflowStatusDto.setProjectId(projectId);
        return projectWorkflowStatusDto;
    }
}
