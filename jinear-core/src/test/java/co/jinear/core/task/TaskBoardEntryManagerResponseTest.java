package co.jinear.core.task;

import co.jinear.core.converter.task.TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter;
import co.jinear.core.converter.task.TaskBoardEntryInitializeRequestConverter;
import co.jinear.core.converter.task.TaskDtoToTaskBoardEntryDtoConverter;
import co.jinear.core.manager.task.TaskBoardEntryManager;
import co.jinear.core.model.dto.task.PlainTaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.dto.task.TaskBoardEntryDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.request.task.TaskBoardEntryFilterRequest;
import co.jinear.core.model.response.task.TaskBoardEntryPaginatedResponse;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryListingService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryOperationService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static co.jinear.core.task.HiddenRelatedTaskFixture.TEAM_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.membershipOfViewerWhoSeesOnlyTheirOwnTasks;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.viewerSeesOnlyTheirOwnTasksInTheTeam;

class TaskBoardEntryManagerResponseTest {

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskBoardEntryListingService taskBoardEntryListingService = Mockito.mock(TaskBoardEntryListingService.class);
    private final TaskBoardRetrieveService taskBoardRetrieveService = Mockito.mock(TaskBoardRetrieveService.class);
    private final TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter taskBoardEntryFilterRequestToTaskSearchFilterVoConverter = Mockito.mock(TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter.class);
    private final TeamMemberRetrieveService teamMemberRetrieveService = Mockito.mock(TeamMemberRetrieveService.class);
    private final TaskListingService taskListingService = Mockito.mock(TaskListingService.class);
    private final TaskBoardEntryManager taskBoardEntryManager = new TaskBoardEntryManager(
            Mockito.mock(TaskBoardAccessValidator.class),
            Mockito.mock(TaskAccessValidator.class),
            sessionInfoService,
            Mockito.mock(TaskBoardEntryOperationService.class),
            Mockito.mock(TaskBoardEntryRetrieveService.class),
            taskBoardEntryListingService,
            Mockito.mock(TaskBoardEntryInitializeRequestConverter.class),
            Mockito.mock(PassiveService.class),
            taskBoardRetrieveService,
            Mockito.mock(TaskActivityService.class),
            Mockito.mock(TaskRetrieveService.class),
            taskBoardEntryFilterRequestToTaskSearchFilterVoConverter,
            teamMemberRetrieveService,
            taskListingService,
            new TaskDtoToTaskBoardEntryDtoConverter(),
            maskServiceThatRetrievesMembershipsFrom(teamMemberRetrieveService));

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
    }

    @Test
    void theEntriesOfABoardHaveTheRelatedTasksHiddenFromTheViewerMasked() {
        TaskBoardEntryDto entry = new TaskBoardEntryDto();
        entry.setTask(taskOfViewerWithASubtaskOfSomeoneElse());
        Mockito.when(taskBoardEntryListingService.retrieveTaskBoardEntries("board-1", 0)).thenReturn(new PageImpl<>(List.of(entry)));
        viewerSeesOnlyTheirOwnTasksInTheTeam(teamMemberRetrieveService);

        TaskBoardEntryPaginatedResponse response = taskBoardEntryManager.retrieveFromTaskBoard("board-1", 0);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getTaskListEntryDtoPageDto().getContent().getFirst().getTask());
    }

    @Test
    void theFilteredEntriesOfABoardHaveTheRelatedTasksHiddenFromTheViewerMaskedWithTheMembershipAlreadyRetrieved() {
        TaskBoardDto board = new TaskBoardDto();
        board.setTaskBoardId("board-1");
        board.setWorkspaceId(WORKSPACE_ID);
        board.setTeamId(TEAM_ID);
        PlainTaskBoardEntryDto entryOnBoard = new PlainTaskBoardEntryDto();
        entryOnBoard.setTaskBoardEntryId("entry-1");
        entryOnBoard.setTaskBoardId("board-1");
        TaskDto taskOnBoard = taskOfViewerWithASubtaskOfSomeoneElse();
        taskOnBoard.setTaskBoardEntries(Set.of(entryOnBoard));
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        Mockito.when(taskBoardRetrieveService.retrieve("board-1")).thenReturn(board);
        Mockito.when(teamMemberRetrieveService.retrieveMembership(WORKSPACE_ID, TEAM_ID, VIEWER)).thenReturn(Optional.of(membershipOfViewerWhoSeesOnlyTheirOwnTasks()));
        Mockito.when(taskBoardEntryFilterRequestToTaskSearchFilterVoConverter.convert(Mockito.eq("board-1"), Mockito.any(), Mockito.eq(0), Mockito.anyList())).thenReturn(taskSearchFilterVo);
        Mockito.when(taskListingService.filterTasks(taskSearchFilterVo)).thenReturn(new PageImpl<>(List.of(taskOnBoard)));

        TaskBoardEntryPaginatedResponse response = taskBoardEntryManager.filterFromTaskBoard("board-1", new TaskBoardEntryFilterRequest(), 0);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getTaskListEntryDtoPageDto().getContent().getFirst().getTask());
        Mockito.verify(teamMemberRetrieveService, Mockito.never()).retrieveMemberships(Mockito.any(), Mockito.any(), Mockito.any());
    }
}
