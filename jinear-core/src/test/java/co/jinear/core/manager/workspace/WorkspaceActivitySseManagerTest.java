package co.jinear.core.manager.workspace;

import co.jinear.core.config.properties.SseProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityFilterService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.codec.ServerSentEvent;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceActivitySseManagerTest extends BaseTest {

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private SseProperties sseProperties;
    @Mock
    private ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;
    @Mock
    private WorkspaceActivityFilterService workspaceActivityFilterService;

    private WorkspaceActivitySseManager workspaceActivitySseManager;

    @BeforeEach
    void setUp() {
        workspaceActivitySseManager = new WorkspaceActivitySseManager(
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                sseProperties,
                projectMembershipProjectVisibilityTypeMapConverter,
                workspaceActivityFilterService,
                maskServiceThatRetrievesMembershipsFrom(projectMemberRetrieveService)
        );
    }

    @Test
    void should_mask_related_tasks_hidden_from_viewer_in_latest_activity_with_memberships_already_retrieved() {
        WorkspaceActivityDto activityOnTask = new WorkspaceActivityDto();
        activityOnTask.setRelatedTask(taskOfViewerWithASubtaskOfSomeoneElse());
        List<ProjectMemberDto> memberships = List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks());
        PageImpl<WorkspaceActivityDto> activityPage = new PageImpl<>(List.of(activityOnTask));
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(sseProperties.getLatestActivityInterval()).thenReturn(0);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(memberships);
        when(workspaceActivityFilterService.filterActivities(any(WorkspaceActivityFilterVo.class))).thenReturn(activityPage);

        ServerSentEvent<WorkspaceActivityListResponse> firstEvent = workspaceActivitySseManager.retrieveWorkspaceLatestActivity(WORKSPACE_ID).blockFirst(Duration.ofSeconds(5));

        assertThat(firstEvent).isNotNull();
        WorkspaceActivityDto latestActivity = firstEvent.data().getWorkspaceActivityDtoPageDto().getContent().getFirst();
        assertTheSubtaskOfSomeoneElseIsMasked(latestActivity.getRelatedTask());
        verify(projectMemberRetrieveService, never()).retrieveMemberships(any(), any(), any());
    }

    @Test
    void should_emit_latest_activity_event_filtered_by_project_visibility_map() {
        List<ProjectMemberDto> memberships = List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks());
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, memberships);
        PageImpl<WorkspaceActivityDto> activityPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        when(sseProperties.getLatestActivityInterval()).thenReturn(0);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(memberships);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(projectMemberMap);
        when(workspaceActivityFilterService.filterActivities(any(WorkspaceActivityFilterVo.class))).thenReturn(activityPage);

        ServerSentEvent<WorkspaceActivityListResponse> firstEvent = workspaceActivitySseManager.retrieveWorkspaceLatestActivity(WORKSPACE_ID).blockFirst(Duration.ofSeconds(5));

        assertThat(firstEvent).isNotNull();
        assertThat(firstEvent.id()).isEqualTo("0");
        assertThat(firstEvent.event()).isEqualTo("workspace-activity");
        ArgumentCaptor<WorkspaceActivityFilterVo> voCaptor = ArgumentCaptor.forClass(WorkspaceActivityFilterVo.class);
        verify(workspaceActivityFilterService).filterActivities(voCaptor.capture());
        WorkspaceActivityFilterVo workspaceActivityFilterVo = voCaptor.getValue();
        assertThat(workspaceActivityFilterVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityFilterVo.getProjectMemberMap()).isSameAs(projectMemberMap);
        assertThat(workspaceActivityFilterVo.getSize()).isEqualTo(1);
    }

    @Test
    void should_throw_exception_before_streaming_when_account_has_no_workspace_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(VIEWER, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceActivitySseManager.retrieveWorkspaceLatestActivity(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(sseProperties, projectMemberRetrieveService, workspaceActivityFilterService);
    }
}
