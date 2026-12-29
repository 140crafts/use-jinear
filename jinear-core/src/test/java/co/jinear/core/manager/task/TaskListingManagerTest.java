package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskFilterRequestConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.response.task.TaskListingPaginatedResponse;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.validator.task.TaskCustomFieldFilterValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
    private static final String BOARD_ID = "board-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private TaskListingService taskListingService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskFilterRequestConverter taskFilterRequestConverter;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    @Mock
    private TaskCustomFieldFilterValidator taskCustomFieldFilterValidator;

    private TaskListingManager taskListingManager;

    @BeforeEach
    void setUp() {
        taskListingManager = new TaskListingManager(
                sessionInfoService,
                workspaceValidator,
                taskListingService,
                projectMemberRetrieveService,
                taskFilterRequestConverter,
                taskProjectVisibilityMaskService,
                taskCustomFieldFilterValidator
        );
    }

    @Test
    void should_filter_tasks_of_memberships_in_active_projects_with_hidden_relations_masked_and_keep_page_info() {
        TaskFilterRequest request = buildRequest();
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        List<TaskDto> listedTasks = List.of(new TaskDto());
        List<TaskDto> tasksWithHiddenRelationsMasked = List.of(new TaskDto());
        Page<TaskDto> taskDtoPage = new PageImpl<>(listedTasks, PageRequest.of(2, 1), 7);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskFilterRequestConverter.convert(request, memberships)).thenReturn(taskSearchFilterVo);
        when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(taskDtoPage);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, listedTasks)).thenReturn(tasksWithHiddenRelationsMasked);

        TaskListingPaginatedResponse response = taskListingManager.filterTasks(request);

        assertThat(response.getTaskDtoPage().getContent()).isEqualTo(tasksWithHiddenRelationsMasked);
        assertThat(response.getTaskDtoPage().getNumber()).isEqualTo(2);
        assertThat(response.getTaskDtoPage().getTotalElements()).isEqualTo(7);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, projectMemberRetrieveService, taskFilterRequestConverter, taskListingService,
                taskProjectVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(taskFilterRequestConverter).convert(request, memberships);
        inOrder.verify(taskListingService).filterTasks(taskSearchFilterVo);
        inOrder.verify(taskProjectVisibilityMaskService).maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, listedTasks);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_filter_tasks_with_memberships_of_requested_projects_only() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID))).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
        verify(projectMemberRetrieveService).retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID));
    }

    @Test
    void should_filter_tasks_with_memberships_in_active_projects_when_project_list_is_empty() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of());
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_refuse_board_order_sort_when_no_board_is_given() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NotValidException.class)
                .hasMessage("task.filter.task-board-order-single-board");

        verifyNoInteractions(workspaceValidator, projectMemberRetrieveService, taskListingService);
    }

    @Test
    void should_refuse_board_order_sort_when_two_boards_are_given() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);
        request.setTaskboardIds(List.of(BOARD_ID, "board-2"));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NotValidException.class)
                .hasMessage("task.filter.task-board-order-single-board");

        verifyNoInteractions(workspaceValidator, projectMemberRetrieveService, taskListingService);
    }

    @Test
    void should_filter_tasks_in_board_order_when_exactly_one_board_is_given() {
        TaskFilterRequest request = buildRequest();
        request.setSort(FilterSort.TASK_BOARD_ORDER);
        request.setTaskboardIds(List.of(BOARD_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_refuse_filter_when_project_list_has_a_blank_element() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(Arrays.asList(PROJECT_ID, " "));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(workspaceValidator, projectMemberRetrieveService, taskListingService);
    }

    @Test
    void should_refuse_filter_when_account_is_not_in_workspace() {
        TaskFilterRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberRetrieveService, taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_refuse_filter_when_account_is_not_member_of_every_requested_project() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID, OTHER_PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID, OTHER_PROJECT_ID))).thenReturn(memberships);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_refuse_filter_when_a_membership_is_not_of_the_requested_project() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(OTHER_PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(OTHER_PROJECT_ID))).thenReturn(memberships);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_refuse_filter_when_guest_is_in_project_that_shows_tasks_only_to_owner_assignee_and_admins() {
        TaskFilterRequest request = buildRequest();
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.GUEST));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        assertThatThrownBy(() -> taskListingManager.filterTasks(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskFilterRequestConverter, taskListingService);
    }

    @Test
    void should_filter_tasks_for_guest_in_project_that_shows_tasks_to_all_members() {
        TaskFilterRequest request = buildRequest();
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.GUEST));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskListingService).filterTasks(taskSearchFilterVo);
    }

    @Test
    void should_accept_custom_fields_of_the_project_when_exactly_one_project_is_requested() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        List<TaskCustomFieldFilterVo> customFieldFilters = List.of(new TaskCustomFieldFilterVo());
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        taskSearchFilterVo.setCustomFieldFilters(customFieldFilters);
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID))).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskCustomFieldFilterValidator).validateFieldsAreAvailableAndFiltersMatchFieldTypes(customFieldFilters, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_accept_only_workspace_custom_fields_when_more_than_one_project_is_requested() {
        TaskFilterRequest request = buildRequest();
        request.setProjectIdList(List.of(PROJECT_ID, OTHER_PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(
                buildMembership(PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER),
                buildMembership(OTHER_PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        List<TaskCustomFieldFilterVo> customFieldFilters = List.of(new TaskCustomFieldFilterVo());
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        taskSearchFilterVo.setCustomFieldFilters(customFieldFilters);
        givenAccountAndListing(memberships, request, taskSearchFilterVo);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(PROJECT_ID, OTHER_PROJECT_ID))).thenReturn(memberships);

        taskListingManager.filterTasks(request);

        verify(taskCustomFieldFilterValidator).validateFieldsAreAvailableAndFiltersMatchFieldTypes(customFieldFilters, WORKSPACE_ID, null);
    }

    private void givenAccountAndListing(List<ProjectMemberDto> memberships, TaskFilterRequest request, TaskSearchFilterVo taskSearchFilterVo) {
        Page<TaskDto> taskDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(taskFilterRequestConverter.convert(request, memberships)).thenReturn(taskSearchFilterVo);
        when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(taskDtoPage);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, List.of())).thenReturn(List.of());
    }

    private TaskFilterRequest buildRequest() {
        TaskFilterRequest request = new TaskFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        return request;
    }

    private ProjectMemberDto buildMembership(String projectId, ProjectTaskVisibilityType taskVisibility, ProjectMemberRoleType role) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(projectId);
        projectDto.setTaskVisibility(taskVisibility);
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setProjectId(projectId);
        projectMemberDto.setProject(projectDto);
        projectMemberDto.setRole(role);
        return projectMemberDto;
    }
}
