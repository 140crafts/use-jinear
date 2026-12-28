package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceActivityFilterRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityFilterService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.PROJECT_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertOnlyTheTaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.relationFromTaskOfViewerToTaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceActivityFilterManagerTest extends BaseTest {

    private static final String OTHER_PROJECT_ID = "project-2";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private WorkspaceActivityFilterRequestConverter workspaceActivityFilterRequestConverter;
    @Mock
    private WorkspaceActivityFilterService workspaceActivityFilterService;

    private WorkspaceActivityFilterManager workspaceActivityFilterManager;

    @BeforeEach
    void setUp() {
        workspaceActivityFilterManager = new WorkspaceActivityFilterManager(
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                workspaceActivityFilterRequestConverter,
                workspaceActivityFilterService,
                maskServiceThatRetrievesMembershipsFrom(projectMemberRetrieveService)
        );
    }

    @Test
    void should_mask_tasks_hidden_from_viewer_in_each_activity_with_memberships_already_retrieved() {
        WorkspaceActivityFilterRequest request = buildRequest(null);
        List<ProjectMemberDto> membershipsOfViewer = List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks());
        WorkspaceActivityFilterVo workspaceActivityFilterVo = new WorkspaceActivityFilterVo();
        WorkspaceActivityDto activityOnTask = new WorkspaceActivityDto();
        activityOnTask.setRelatedTask(taskOfViewerWithASubtaskOfSomeoneElse());
        WorkspaceActivityDto activityWithoutTask = new WorkspaceActivityDto();
        WorkspaceActivityDto activityOfANewRelationToAHiddenTask = new WorkspaceActivityDto();
        activityOfANewRelationToAHiddenTask.setProjectId(PROJECT_ID);
        activityOfANewRelationToAHiddenTask.setNewTaskRelationDto(relationFromTaskOfViewerToTaskOfSomeoneElse());
        PageImpl<WorkspaceActivityDto> activityPage = new PageImpl<>(List.of(activityOnTask, activityWithoutTask, activityOfANewRelationToAHiddenTask));
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(membershipsOfViewer);
        when(workspaceActivityFilterRequestConverter.convert(request, membershipsOfViewer)).thenReturn(workspaceActivityFilterVo);
        when(workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo)).thenReturn(activityPage);

        WorkspaceActivityListResponse response = workspaceActivityFilterManager.filterActivities(request);

        List<WorkspaceActivityDto> activities = response.getWorkspaceActivityDtoPageDto().getContent();
        assertTheSubtaskOfSomeoneElseIsMasked(activities.getFirst().getRelatedTask());
        assertThat(activities.get(1).getRelatedTask()).isNull();
        assertOnlyTheTaskOfSomeoneElseIsMasked(activities.get(2).getNewTaskRelationDto());
        verify(projectMemberRetrieveService, never()).retrieveMemberships(any(), any(), any());
    }

    @Test
    void should_keep_paging_information_of_filtered_activities() {
        WorkspaceActivityFilterRequest request = buildRequest(null);
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.GUEST));
        WorkspaceActivityFilterVo workspaceActivityFilterVo = new WorkspaceActivityFilterVo();
        WorkspaceActivityDto activity = new WorkspaceActivityDto();
        PageImpl<WorkspaceActivityDto> activityPage = new PageImpl<>(List.of(activity), PageRequest.of(1, 1), 3);
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(memberships);
        when(workspaceActivityFilterRequestConverter.convert(request, memberships)).thenReturn(workspaceActivityFilterVo);
        when(workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo)).thenReturn(activityPage);

        WorkspaceActivityListResponse response = workspaceActivityFilterManager.filterActivities(request);

        assertThat(response.getWorkspaceActivityDtoPageDto().getContent()).containsExactly(activity);
        assertThat(response.getWorkspaceActivityDtoPageDto().getTotalElements()).isEqualTo(3);
        assertThat(response.getWorkspaceActivityDtoPageDto().getNumber()).isEqualTo(1);
    }

    @Test
    void should_retrieve_only_memberships_of_requested_projects() {
        List<String> projectIdList = List.of(PROJECT_ID);
        WorkspaceActivityFilterRequest request = buildRequest(projectIdList);
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        WorkspaceActivityFilterVo workspaceActivityFilterVo = new WorkspaceActivityFilterVo();
        PageImpl<WorkspaceActivityDto> activityPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, VIEWER, projectIdList)).thenReturn(memberships);
        when(workspaceActivityFilterRequestConverter.convert(request, memberships)).thenReturn(workspaceActivityFilterVo);
        when(workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo)).thenReturn(activityPage);

        WorkspaceActivityListResponse response = workspaceActivityFilterManager.filterActivities(request);

        assertThat(response.getWorkspaceActivityDtoPageDto().getContent()).isEmpty();
        verify(projectMemberRetrieveService, never()).retrieveAllProjectMembershipsOfAnAccount(any(), any());
        verify(workspaceValidator).validateHasAccess(VIEWER, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_is_not_member_of_every_requested_project() {
        List<String> projectIdList = List.of(PROJECT_ID, OTHER_PROJECT_ID);
        WorkspaceActivityFilterRequest request = buildRequest(projectIdList);
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, VIEWER, projectIdList)).thenReturn(memberships);

        assertThatThrownBy(() -> workspaceActivityFilterManager.filterActivities(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceActivityFilterRequestConverter, workspaceActivityFilterService);
    }

    @Test
    void should_throw_exception_when_project_id_list_has_a_blank_element() {
        WorkspaceActivityFilterRequest request = buildRequest(List.of(PROJECT_ID, " "));
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);

        assertThatThrownBy(() -> workspaceActivityFilterManager.filterActivities(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(projectMemberRetrieveService, workspaceActivityFilterService);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        WorkspaceActivityFilterRequest request = buildRequest(null);
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(VIEWER, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceActivityFilterManager.filterActivities(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService, workspaceActivityFilterService);
    }

    @Test
    void should_throw_exception_when_guest_is_in_project_with_restricted_task_visibility() {
        WorkspaceActivityFilterRequest request = buildRequest(null);
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.GUEST));
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(memberships);

        assertThatThrownBy(() -> workspaceActivityFilterManager.filterActivities(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceActivityFilterService);
    }

    @ParameterizedTest
    @EnumSource(value = ProjectMemberRoleType.class, names = {"ADMIN", "MEMBER"})
    void should_filter_activities_when_admin_or_member_is_in_project_with_restricted_task_visibility(ProjectMemberRoleType role) {
        WorkspaceActivityFilterRequest request = buildRequest(null);
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, role));
        WorkspaceActivityFilterVo workspaceActivityFilterVo = new WorkspaceActivityFilterVo();
        PageImpl<WorkspaceActivityDto> activityPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(memberships);
        when(workspaceActivityFilterRequestConverter.convert(request, memberships)).thenReturn(workspaceActivityFilterVo);
        when(workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo)).thenReturn(activityPage);

        WorkspaceActivityListResponse response = workspaceActivityFilterManager.filterActivities(request);

        assertThat(response.getWorkspaceActivityDtoPageDto().getContent()).isEmpty();
    }

    private WorkspaceActivityFilterRequest buildRequest(List<String> projectIdList) {
        WorkspaceActivityFilterRequest request = new WorkspaceActivityFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectIdList(projectIdList);
        return request;
    }

    private ProjectMemberDto buildMembership(String projectId, ProjectTaskVisibilityType taskVisibility, ProjectMemberRoleType role) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(projectId);
        projectDto.setTaskVisibility(taskVisibility);
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setAccountId(VIEWER);
        projectMemberDto.setProjectId(projectId);
        projectMemberDto.setRole(role);
        projectMemberDto.setProject(projectDto);
        return projectMemberDto;
    }
}
