package co.jinear.core.workspace;

import co.jinear.core.config.properties.SseProperties;
import co.jinear.core.converter.team.TeamMembershipTeamVisibilityTypeMapConverter;
import co.jinear.core.manager.workspace.WorkspaceActivitySseManager;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityFilterService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.codec.ServerSentEvent;

import java.time.Duration;
import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceActivitySseManagerResponseTest {

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final SseProperties sseProperties = Mockito.mock(SseProperties.class);
    private final WorkspaceActivityFilterService workspaceActivityFilterService = Mockito.mock(WorkspaceActivityFilterService.class);
    private final WorkspaceActivitySseManager workspaceActivitySseManager = new WorkspaceActivitySseManager(
            sessionInfoService,
            Mockito.mock(WorkspaceValidator.class),
            teamMemberRetrieveService,
            sseProperties,
            Mockito.mock(TeamMembershipTeamVisibilityTypeMapConverter.class),
            workspaceActivityFilterService,
            maskServiceThatRetrievesMembershipsFrom(teamMemberRetrieveService));

    @Test
    void theLatestActivityHasTheRelatedTasksHiddenFromTheViewerMaskedWithTheMembershipsAlreadyRetrieved() {
        WorkspaceActivityDto activityOnTask = new WorkspaceActivityDto();
        activityOnTask.setRelatedTask(taskOfViewerWithASubtaskOfSomeoneElse());
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        Mockito.when(sseProperties.getLatestActivityInterval()).thenReturn(0);
        Mockito.when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks()));
        Mockito.when(workspaceActivityFilterService.filterActivities(Mockito.any(WorkspaceActivityFilterVo.class))).thenReturn(new PageImpl<>(List.of(activityOnTask)));

        ServerSentEvent<WorkspaceActivityListResponse> firstEvent = workspaceActivitySseManager.retrieveWorkspaceLatestActivity(WORKSPACE_ID).blockFirst(Duration.ofSeconds(5));

        assertThat(firstEvent).isNotNull();
        assertTheSubtaskOfSomeoneElseIsMasked(firstEvent.data().getWorkspaceActivityDtoPageDto().getContent().getFirst().getRelatedTask());
        Mockito.verify(teamMemberRetrieveService, Mockito.never()).retrieveMemberships(Mockito.any(), Mockito.any(), Mockito.any());
    }
}
