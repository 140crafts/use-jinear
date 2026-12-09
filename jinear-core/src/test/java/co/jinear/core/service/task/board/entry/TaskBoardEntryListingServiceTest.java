package co.jinear.core.service.task.board.entry;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskBoardEntryDtoConverter;
import co.jinear.core.model.dto.task.TaskBoardEntryDetailedDto;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.repository.TaskBoardEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskBoardEntryListingServiceTest extends BaseTest {

    private static final String TASK_ID = "task-1";

    @Mock
    private TaskBoardEntryRepository taskBoardEntryRepository;
    @Mock
    private TaskBoardEntryDtoConverter taskBoardEntryDtoConverter;

    private TaskBoardEntryListingService taskBoardEntryListingService;

    @BeforeEach
    void setUp() {
        taskBoardEntryListingService = new TaskBoardEntryListingService(taskBoardEntryRepository, taskBoardEntryDtoConverter);
    }

    @Test
    void should_retrieve_all_entries_of_task_as_detailed_dtos_with_page_of_500() {
        TaskBoardEntry firstEntry = new TaskBoardEntry();
        TaskBoardEntry secondEntry = new TaskBoardEntry();
        TaskBoardEntryDetailedDto firstDto = new TaskBoardEntryDetailedDto();
        TaskBoardEntryDetailedDto secondDto = new TaskBoardEntryDetailedDto();
        when(taskBoardEntryRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateDesc(TASK_ID, PageRequest.of(0, 500))).thenReturn(List.of(firstEntry, secondEntry));
        when(taskBoardEntryDtoConverter.mapDetailed(firstEntry)).thenReturn(firstDto);
        when(taskBoardEntryDtoConverter.mapDetailed(secondEntry)).thenReturn(secondDto);

        List<TaskBoardEntryDetailedDto> result = taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask(TASK_ID);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void should_return_empty_list_when_task_is_on_no_board() {
        when(taskBoardEntryRepository.findAllByTaskIdAndPassiveIdIsNullOrderByCreatedDateDesc(TASK_ID, PageRequest.of(0, 500))).thenReturn(List.of());

        List<TaskBoardEntryDetailedDto> result = taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask(TASK_ID);

        assertThat(result).isEmpty();
    }
}
