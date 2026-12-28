package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.task.TaskSearchRequest;
import co.jinear.core.model.response.task.TaskSearchResponse;
import co.jinear.core.model.vo.task.TaskFtsSearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskSearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskSearchManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String QUERY = "release";
    private static final String OPEN_PROJECT_ID = "project-open";
    private static final String HIDDEN_PROJECT_ID = "project-hidden";
    private static final String ADMIN_OF_HIDDEN_PROJECT_ID = "project-hidden-admin";

    @Mock
    private TaskSearchService taskSearchService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    private TaskSearchManager taskSearchManager;

    @BeforeEach
    void setUp() {
        taskSearchManager = new TaskSearchManager(
                taskSearchService,
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                taskProjectVisibilityMaskService
        );
    }

    @Test
    void should_search_tasks_with_hidden_relations_masked_and_keep_page_info() {
        TaskSearchRequest request = buildRequest();
        List<ProjectMemberDto> memberships = List.of(buildMembership(HIDDEN_PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.MEMBER));
        List<TaskDto> foundTasks = List.of(new TaskDto());
        List<TaskDto> tasksWithHiddenRelationsMasked = List.of(new TaskDto());
        Page<TaskDto> taskDtoPage = new PageImpl<>(foundTasks, PageRequest.of(1, 1), 3);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskSearchService.search(any(TaskFtsSearchVo.class))).thenReturn(taskDtoPage);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, foundTasks)).thenReturn(tasksWithHiddenRelationsMasked);

        TaskSearchResponse response = taskSearchManager.searchTask(request, 1);

        assertThat(response.getResult().getContent()).isEqualTo(tasksWithHiddenRelationsMasked);
        assertThat(response.getResult().getNumber()).isEqualTo(1);
        assertThat(response.getResult().getTotalElements()).isEqualTo(3);
        InOrder inOrder = inOrder(sessionInfoService, workspaceValidator, projectMemberRetrieveService, taskSearchService, taskProjectVisibilityMaskService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(taskSearchService).search(any(TaskFtsSearchVo.class));
        inOrder.verify(taskProjectVisibilityMaskService).maskRelationsHiddenFromAccountInEachTask(ACCOUNT_ID, memberships, foundTasks);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_search_open_projects_and_admin_projects_fully_and_hidden_projects_by_owner_or_assignee() {
        TaskSearchRequest request = buildRequest();
        List<ProjectMemberDto> memberships = List.of(
                buildMembership(OPEN_PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.GUEST),
                buildMembership(HIDDEN_PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.MEMBER),
                buildMembership(ADMIN_OF_HIDDEN_PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, ProjectMemberRoleType.ADMIN));
        Page<TaskDto> taskDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(memberships);
        when(taskSearchService.search(any(TaskFtsSearchVo.class))).thenReturn(taskDtoPage);

        taskSearchManager.searchTask(request, 2);

        ArgumentCaptor<TaskFtsSearchVo> taskFtsSearchVoCaptor = ArgumentCaptor.forClass(TaskFtsSearchVo.class);
        verify(taskSearchService).search(taskFtsSearchVoCaptor.capture());
        TaskFtsSearchVo taskFtsSearchVo = taskFtsSearchVoCaptor.getValue();
        assertThat(taskFtsSearchVo.getQuery()).isEqualTo(QUERY);
        assertThat(taskFtsSearchVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(taskFtsSearchVo.getVisibleToAllProjectIds()).containsExactly(OPEN_PROJECT_ID, ADMIN_OF_HIDDEN_PROJECT_ID);
        assertThat(taskFtsSearchVo.getOwnerOrAssigneeProjectIds()).containsExactly(HIDDEN_PROJECT_ID);
        assertThat(taskFtsSearchVo.getAssignedTo()).isEqualTo(ACCOUNT_ID);
        assertThat(taskFtsSearchVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(taskFtsSearchVo.getPage()).isEqualTo(2);
    }

    @Test
    void should_search_only_memberships_of_requested_projects() {
        TaskSearchRequest request = buildRequest();
        request.setProjectIdList(List.of(OPEN_PROJECT_ID));
        List<ProjectMemberDto> memberships = List.of(buildMembership(OPEN_PROJECT_ID, ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, ProjectMemberRoleType.MEMBER));
        Page<TaskDto> taskDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, List.of(OPEN_PROJECT_ID))).thenReturn(memberships);
        when(taskSearchService.search(any(TaskFtsSearchVo.class))).thenReturn(taskDtoPage);

        taskSearchManager.searchTask(request, 0);

        ArgumentCaptor<TaskFtsSearchVo> taskFtsSearchVoCaptor = ArgumentCaptor.forClass(TaskFtsSearchVo.class);
        verify(taskSearchService).search(taskFtsSearchVoCaptor.capture());
        assertThat(taskFtsSearchVoCaptor.getValue().getVisibleToAllProjectIds()).containsExactly(OPEN_PROJECT_ID);
        assertThat(taskFtsSearchVoCaptor.getValue().getOwnerOrAssigneeProjectIds()).isEmpty();
    }

    @Test
    void should_refuse_search_when_account_is_not_in_workspace() {
        TaskSearchRequest request = buildRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> taskSearchManager.searchTask(request, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(projectMemberRetrieveService, taskSearchService, taskProjectVisibilityMaskService);
    }

    @Test
    void should_refuse_search_when_project_list_has_a_blank_element() {
        TaskSearchRequest request = buildRequest();
        request.setProjectIdList(Arrays.asList(OPEN_PROJECT_ID, ""));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        assertThatThrownBy(() -> taskSearchManager.searchTask(request, 0))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(projectMemberRetrieveService, taskSearchService);
    }

    private TaskSearchRequest buildRequest() {
        TaskSearchRequest request = new TaskSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setQuery(QUERY);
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
