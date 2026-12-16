package co.jinear.core.service.task.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.ChecklistDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.entity.task.Checklist;
import co.jinear.core.repository.task.ChecklistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class ChecklistRetrieveServiceTest extends BaseTest {

    private static final String CHECKLIST_ID = "checklist-1";
    private static final String TASK_ID = "task-1";

    @Mock
    private ChecklistRepository checklistRepository;
    @Mock
    private ChecklistDtoConverter checklistDtoConverter;

    private ChecklistRetrieveService checklistRetrieveService;

    @BeforeEach
    void setUp() {
        checklistRetrieveService = new ChecklistRetrieveService(checklistRepository, checklistDtoConverter);
    }

    @Test
    void should_retrieve_active_checklist_as_dto() {
        Checklist checklist = new Checklist();
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRepository.findByChecklistIdAndPassiveIdIsNull(CHECKLIST_ID)).thenReturn(Optional.of(checklist));
        when(checklistDtoConverter.convert(checklist)).thenReturn(checklistDto);

        ChecklistDto result = checklistRetrieveService.retrieve(CHECKLIST_ID);

        assertThat(result).isSameAs(checklistDto);
    }

    @Test
    void should_throw_exception_when_checklist_is_not_found_or_passive() {
        when(checklistRepository.findByChecklistIdAndPassiveIdIsNull(CHECKLIST_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistRetrieveService.retrieve(CHECKLIST_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_checklist_including_passive() {
        Checklist checklist = new Checklist();
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRepository.findByChecklistId(CHECKLIST_ID)).thenReturn(Optional.of(checklist));
        when(checklistDtoConverter.convert(checklist)).thenReturn(checklistDto);

        ChecklistDto result = checklistRetrieveService.retrieveIncludingPassive(CHECKLIST_ID);

        assertThat(result).isSameAs(checklistDto);
    }

    @Test
    void should_throw_exception_when_checklist_including_passive_is_not_found() {
        when(checklistRepository.findByChecklistId(CHECKLIST_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistRetrieveService.retrieveIncludingPassive(CHECKLIST_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_checklist_entity() {
        Checklist checklist = new Checklist();
        when(checklistRepository.findByChecklistIdAndPassiveIdIsNull(CHECKLIST_ID)).thenReturn(Optional.of(checklist));

        Checklist result = checklistRetrieveService.retrieveEntity(CHECKLIST_ID);

        assertThat(result).isSameAs(checklist);
    }

    @Test
    void should_throw_exception_when_checklist_entity_is_not_found() {
        when(checklistRepository.findByChecklistIdAndPassiveIdIsNull(CHECKLIST_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistRetrieveService.retrieveEntity(CHECKLIST_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_true_when_task_has_active_checklist() {
        when(checklistRepository.countAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(2L);

        boolean result = checklistRetrieveService.hasChecklist(TASK_ID);

        assertThat(result).isTrue();
    }

    @Test
    void should_return_false_when_task_has_no_active_checklist() {
        when(checklistRepository.countAllByTaskIdAndPassiveIdIsNull(TASK_ID)).thenReturn(0L);

        boolean result = checklistRetrieveService.hasChecklist(TASK_ID);

        assertThat(result).isFalse();
    }
}
