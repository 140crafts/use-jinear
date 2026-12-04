package co.jinear.core.task;

import co.jinear.core.manager.task.TaskBoardListingManager;
import co.jinear.core.model.dto.task.TaskBoardEntryDetailedDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.response.task.TaskAndTaskBoardRelationResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.board.TaskBoardListingService;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryListingService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;

import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.TEAM_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.viewerSeesOnlyTheirOwnTasksInTheTeam;

class TaskBoardListingManagerResponseTest {

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskBoardListingService taskBoardListingService = Mockito.mock(TaskBoardListingService.class);
    private final TaskBoardEntryListingService taskBoardEntryListingService = Mockito.mock(TaskBoardEntryListingService.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskBoardListingManager taskBoardListingManager = new TaskBoardListingManager(
            Mockito.mock(WorkspaceValidator.class),
            Mockito.mock(TeamAccessValidator.class),
            sessionInfoService,
            taskBoardListingService,
            Mockito.mock(TaskBoardRetrieveService.class),
            Mockito.mock(TaskAccessValidator.class),
            taskBoardEntryListingService,
            taskRetrieveService,
            maskServiceThatRetrievesMembershipsFrom(teamMemberRetrieveService));

    @Test
    void theBoardsOfATaskHaveTheRelatedTasksHiddenFromTheViewerMasked() {
        TaskDto plainTask = new TaskDto();
        plainTask.setWorkspaceId(WORKSPACE_ID);
        plainTask.setTeamId(TEAM_ID);
        TaskBoardEntryDetailedDto entry = new TaskBoardEntryDetailedDto();
        entry.setTaskBoardId("board-1");
        entry.setTask(taskOfViewerWithASubtaskOfSomeoneElse());
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
        Mockito.when(taskRetrieveService.retrievePlain("task-of-viewer")).thenReturn(plainTask);
        Mockito.when(taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask("task-of-viewer")).thenReturn(List.of(entry));
        Mockito.when(taskBoardListingService.retrieveTaskBoardsExcludingSome(List.of("board-1"), WORKSPACE_ID, TEAM_ID, 0)).thenReturn(Page.empty());
        viewerSeesOnlyTheirOwnTasksInTheTeam(teamMemberRetrieveService);

        TaskAndTaskBoardRelationResponse response = taskBoardListingManager.retrieveTasksBoardAndRecentBoards("task-of-viewer", null);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getTaskAndTaskBoardRelation().getAlreadyAddedBoards().getFirst().getTask());
    }
}
