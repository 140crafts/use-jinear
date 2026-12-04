package co.jinear.core.task;

import co.jinear.core.manager.task.TaskMediaManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.task.TaskMediaDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.media.TaskMediaOperationService;
import co.jinear.core.service.task.media.TaskMediaRetrieveService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceMediaLimitQueryService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.TEAM_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.viewerSeesOnlyTheirOwnTasksInTheTeam;

class TaskMediaManagerResponseTest {

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskMediaRetrieveService taskMediaRetrieveService = Mockito.mock(TaskMediaRetrieveService.class);
    private final TeamRetrieveService teamRetrieveService = Mockito.mock(TeamRetrieveService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskMediaManager taskMediaManager = new TaskMediaManager(
            Mockito.mock(TaskMediaOperationService.class),
            taskMediaRetrieveService,
            sessionInfoService,
            Mockito.mock(TaskRetrieveService.class),
            Mockito.mock(TaskAccessValidator.class),
            Mockito.mock(WorkspaceTierValidator.class),
            Mockito.mock(WorkspaceMediaLimitQueryService.class),
            Mockito.mock(TaskActivityService.class),
            Mockito.mock(TeamAccessValidator.class),
            teamRetrieveService,
            Mockito.mock(TaskFtsRefreshService.class),
            Mockito.mock(MediaRetrieveService.class),
            maskServiceThatRetrievesMembershipsFrom(teamMemberRetrieveService));

    @Test
    void theMediaOfATeamHaveTheRelatedTasksHiddenFromTheViewerMasked() {
        TeamDto team = new TeamDto();
        team.setTeamId(TEAM_ID);
        team.setWorkspaceId(WORKSPACE_ID);
        team.setTaskVisibility(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskMediaDto mediaOfTask = new TaskMediaDto();
        mediaOfTask.setTask(taskOfViewerWithASubtaskOfSomeoneElse());
        PageDto<TaskMediaDto> mediaPage = new PageDto<>(new PageImpl<>(List.of(mediaOfTask)));
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        Mockito.when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(team);
        Mockito.when(taskMediaRetrieveService.retrieveAllFromWorkspaceAndTeamAndOwnerOrAssignee(WORKSPACE_ID, TEAM_ID, VIEWER, MediaFileUploadStatusType.COMPLETED, 0)).thenReturn(mediaPage);
        viewerSeesOnlyTheirOwnTasksInTheTeam(teamMemberRetrieveService);

        TaskPaginatedMediaResponse response = taskMediaManager.retrieveTaskMediaListFromTeam(TEAM_ID, 0);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getData().getContent().getFirst().getTask());
    }
}
