package co.jinear.core.service.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDtoDetailedConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskFts;
import co.jinear.core.model.vo.task.TaskFtsSearchVo;
import co.jinear.core.repository.TaskFtsSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskSearchServiceTest extends BaseTest {

    private static final String QUERY = "release";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final List<String> VISIBLE_TO_ALL_PROJECT_IDS = List.of("project-1");
    private static final List<String> OWNER_OR_ASSIGNEE_PROJECT_IDS = List.of("project-2");
    private static final int PAGE_SIZE = 50;

    @Mock
    private TaskFtsSearchRepository taskFtsSearchRepository;
    @Mock
    private TaskDtoDetailedConverter taskDtoDetailedConverter;

    private TaskSearchService taskSearchService;

    @BeforeEach
    void setUp() {
        taskSearchService = new TaskSearchService(
                taskFtsSearchRepository,
                taskDtoDetailedConverter
        );
    }

    @Test
    void should_search_full_text_index_with_page_of_fifty_and_map_found_tasks() {
        TaskFtsSearchVo taskFtsSearchVo = buildSearchVo(QUERY);
        Pageable pageable = PageRequest.of(2, PAGE_SIZE);
        Task task = new Task();
        TaskFts taskFts = new TaskFts();
        taskFts.setTask(task);
        TaskDto taskDto = new TaskDto();
        Page<TaskFts> taskFtsPage = new PageImpl<>(List.of(taskFts), pageable, 101);
        when(taskFtsSearchRepository.search(QUERY, WORKSPACE_ID, VISIBLE_TO_ALL_PROJECT_IDS, OWNER_OR_ASSIGNEE_PROJECT_IDS, ACCOUNT_ID, ACCOUNT_ID, pageable)).thenReturn(taskFtsPage);
        when(taskDtoDetailedConverter.map(task)).thenReturn(taskDto);

        Page<TaskDto> result = taskSearchService.search(taskFtsSearchVo);

        assertThat(result.getContent()).containsExactly(taskDto);
        assertThat(result.getNumber()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(PAGE_SIZE);
        assertThat(result.getTotalElements()).isEqualTo(101);
    }

    @Test
    void should_return_empty_page_without_search_when_query_is_blank() {
        TaskFtsSearchVo taskFtsSearchVo = buildSearchVo(" ");

        Page<TaskDto> result = taskSearchService.search(taskFtsSearchVo);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getNumber()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(PAGE_SIZE);
        verifyNoInteractions(taskFtsSearchRepository, taskDtoDetailedConverter);
    }

    @Test
    void should_return_empty_page_without_search_when_query_is_missing() {
        TaskFtsSearchVo taskFtsSearchVo = buildSearchVo(null);

        Page<TaskDto> result = taskSearchService.search(taskFtsSearchVo);

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(taskFtsSearchRepository, taskDtoDetailedConverter);
    }

    private TaskFtsSearchVo buildSearchVo(String query) {
        TaskFtsSearchVo taskFtsSearchVo = new TaskFtsSearchVo();
        taskFtsSearchVo.setQuery(query);
        taskFtsSearchVo.setWorkspaceId(WORKSPACE_ID);
        taskFtsSearchVo.setVisibleToAllProjectIds(VISIBLE_TO_ALL_PROJECT_IDS);
        taskFtsSearchVo.setOwnerOrAssigneeProjectIds(OWNER_OR_ASSIGNEE_PROJECT_IDS);
        taskFtsSearchVo.setAssignedTo(ACCOUNT_ID);
        taskFtsSearchVo.setOwnerId(ACCOUNT_ID);
        taskFtsSearchVo.setPage(2);
        return taskFtsSearchVo;
    }
}
