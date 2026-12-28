package co.jinear.core.service.task.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskBoardDtoConverter;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.entity.task.TaskBoard;
import co.jinear.core.repository.TaskBoardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskBoardListingServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final int LIST_PAGE_SIZE = 15;
    private static final int SEARCH_PAGE_SIZE = 75;

    @Mock
    private TaskBoardRepository taskBoardRepository;
    @Mock
    private TaskBoardDtoConverter taskBoardDtoConverter;

    private TaskBoardListingService taskBoardListingService;

    @BeforeEach
    void setUp() {
        taskBoardListingService = new TaskBoardListingService(taskBoardRepository, taskBoardDtoConverter);
    }

    @Test
    void should_retrieve_boards_of_project_page_with_list_page_size() {
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(taskBoardRepository.findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_ID, PageRequest.of(2, LIST_PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskBoard)));
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        Page<TaskBoardDto> result = taskBoardListingService.retrieveTaskBoards(WORKSPACE_ID, PROJECT_ID, 2);

        assertThat(result.getContent()).containsExactly(taskBoardDto);
    }

    @Test
    void should_retrieve_boards_excluding_some_with_search_page_size() {
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        List<String> excluded = List.of("board-1");
        when(taskBoardRepository.findAllByTaskBoardIdNotInAndWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(excluded, WORKSPACE_ID, PROJECT_ID, PageRequest.of(0, SEARCH_PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskBoard)));
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        Page<TaskBoardDto> result = taskBoardListingService.retrieveTaskBoardsExcludingSome(excluded, WORKSPACE_ID, PROJECT_ID, 0);

        assertThat(result.getContent()).containsExactly(taskBoardDto);
    }

    @Test
    void should_wrap_name_in_wildcards_when_filtering_boards_of_workspace() {
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(taskBoardRepository.findAllByWorkspaceIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, "%sprint%", PageRequest.of(1, SEARCH_PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskBoard)));
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        Page<TaskBoardDto> result = taskBoardListingService.retrieveTaskBoardsFilterByName(WORKSPACE_ID, "sprint", 1);

        assertThat(result.getContent()).containsExactly(taskBoardDto);
    }

    @Test
    void should_wrap_name_in_wildcards_when_filtering_boards_of_project() {
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        when(taskBoardRepository.findAllByWorkspaceIdAndProjectIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, PROJECT_ID, "%sprint%", PageRequest.of(0, SEARCH_PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskBoard)));
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        Page<TaskBoardDto> result = taskBoardListingService.retrieveTaskBoardsFilterByProjectAndName(WORKSPACE_ID, PROJECT_ID, "sprint", 0);

        assertThat(result.getContent()).containsExactly(taskBoardDto);
    }

    @Test
    void should_wrap_name_in_wildcards_when_filtering_boards_excluding_some() {
        TaskBoard taskBoard = new TaskBoard();
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        List<String> excluded = List.of("board-1", "board-2");
        when(taskBoardRepository.findAllByTaskBoardIdNotInAndWorkspaceIdAndProjectIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(excluded, WORKSPACE_ID, PROJECT_ID, "%sprint%", PageRequest.of(0, SEARCH_PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskBoard)));
        when(taskBoardDtoConverter.convert(taskBoard)).thenReturn(taskBoardDto);

        Page<TaskBoardDto> result = taskBoardListingService.retrieveTaskBoardsExcludingSomeAndFilterByName(excluded, WORKSPACE_ID, PROJECT_ID, "sprint", 0);

        assertThat(result.getContent()).containsExactly(taskBoardDto);
    }

    @Test
    void should_count_boards_of_projects_by_ids() {
        List<String> projectIds = List.of("project-1", "project-2");
        List<String> boardIds = List.of("board-1", "board-2", "board-3");
        when(taskBoardRepository.countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(WORKSPACE_ID, projectIds, boardIds)).thenReturn(3L);

        long result = taskBoardListingService.countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(WORKSPACE_ID, projectIds, boardIds);

        assertThat(result).isEqualTo(3L);
    }
}
