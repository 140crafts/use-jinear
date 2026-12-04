package co.jinear.core.workspace;

import co.jinear.core.converter.workspace.WorkspaceActivityFilterRequestConverter;
import co.jinear.core.manager.workspace.WorkspaceActivityFilterManager;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityFilterService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.TEAM_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertOnlyTheTaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.relationFromTaskOfViewerToTaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceActivityFilterManagerResponseTest {

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final WorkspaceActivityFilterRequestConverter workspaceActivityFilterRequestConverter = Mockito.mock(WorkspaceActivityFilterRequestConverter.class);
    private final WorkspaceActivityFilterService workspaceActivityFilterService = Mockito.mock(WorkspaceActivityFilterService.class);
    private final WorkspaceActivityFilterManager workspaceActivityFilterManager = new WorkspaceActivityFilterManager(
            sessionInfoService,
            Mockito.mock(WorkspaceValidator.class),
            teamMemberRetrieveService,
            workspaceActivityFilterRequestConverter,
            workspaceActivityFilterService,
            maskServiceThatRetrievesMembershipsFrom(teamMemberRetrieveService));

    @Test
    void eachActivityHasTheTasksHiddenFromTheViewerMaskedWithTheMembershipsAlreadyRetrieved() {
        WorkspaceActivityFilterRequest request = new WorkspaceActivityFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        List<TeamMemberDto> membershipsOfViewer = List.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks());
        WorkspaceActivityFilterVo workspaceActivityFilterVo = new WorkspaceActivityFilterVo();
        WorkspaceActivityDto activityOnTask = new WorkspaceActivityDto();
        activityOnTask.setRelatedTask(taskOfViewerWithASubtaskOfSomeoneElse());
        WorkspaceActivityDto activityWithoutTask = new WorkspaceActivityDto();
        WorkspaceActivityDto activityOfANewRelationToAHiddenTask = new WorkspaceActivityDto();
        activityOfANewRelationToAHiddenTask.setTeamId(TEAM_ID);
        activityOfANewRelationToAHiddenTask.setNewTaskRelationDto(relationFromTaskOfViewerToTaskOfSomeoneElse());
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        Mockito.when(teamMemberRetrieveService.retrieveAllTeamMembershipsOfAnAccount(VIEWER, WORKSPACE_ID)).thenReturn(membershipsOfViewer);
        Mockito.when(workspaceActivityFilterRequestConverter.convert(request, membershipsOfViewer)).thenReturn(workspaceActivityFilterVo);
        Mockito.when(workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo)).thenReturn(new PageImpl<>(List.of(activityOnTask, activityWithoutTask, activityOfANewRelationToAHiddenTask)));

        WorkspaceActivityListResponse response = workspaceActivityFilterManager.filterActivities(request);

        List<WorkspaceActivityDto> activities = response.getWorkspaceActivityDtoPageDto().getContent();
        assertTheSubtaskOfSomeoneElseIsMasked(activities.getFirst().getRelatedTask());
        assertThat(activities.get(1).getRelatedTask()).isNull();
        assertOnlyTheTaskOfSomeoneElseIsMasked(activities.get(2).getNewTaskRelationDto());
        Mockito.verify(teamMemberRetrieveService, Mockito.never()).retrieveMemberships(Mockito.any(), Mockito.any(), Mockito.any());
    }
}
