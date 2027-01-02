package co.jinear.core.service.task.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.ChecklistDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.entity.task.Checklist;
import co.jinear.core.model.vo.task.InitializeChecklistItemVo;
import co.jinear.core.model.vo.task.InitializeChecklistOfNewTaskVo;
import co.jinear.core.model.vo.task.InitializeChecklistVo;
import co.jinear.core.repository.task.ChecklistRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class ChecklistServiceTest extends BaseTest {

    private static final String CHECKLIST_ID = "checklist-1";
    private static final String TASK_ID = "task-1";
    private static final String OWNER_ID = "owner-1";

    @Mock
    private ChecklistRepository checklistRepository;
    @Mock
    private ChecklistItemService checklistItemService;
    @Mock
    private ChecklistDtoConverter checklistDtoConverter;
    @Mock
    private ChecklistRetrieveService checklistRetrieveService;
    @Mock
    private PassiveService passiveService;

    private ChecklistService checklistService;

    @BeforeEach
    void setUp() {
        checklistService = new ChecklistService(
                checklistRepository,
                checklistItemService,
                checklistDtoConverter,
                checklistRetrieveService,
                passiveService
        );
    }

    @Test
    void should_save_each_checklist_of_new_task_with_its_items() {
        InitializeChecklistOfNewTaskVo checklistOfNewTaskVo = new InitializeChecklistOfNewTaskVo();
        checklistOfNewTaskVo.setTitle("Release");
        checklistOfNewTaskVo.setItemLabels(List.of("First step"));
        Checklist saved = new Checklist();
        saved.setChecklistId(CHECKLIST_ID);
        when(checklistRepository.saveAndFlush(Mockito.any(Checklist.class))).thenReturn(saved);

        checklistService.initializeChecklistsOfNewTask(TASK_ID, OWNER_ID, List.of(checklistOfNewTaskVo));

        ArgumentCaptor<Checklist> captor = ArgumentCaptor.forClass(Checklist.class);
        Mockito.verify(checklistRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getTaskId()).isEqualTo(TASK_ID);
        assertThat(captor.getValue().getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(captor.getValue().getTitle()).isEqualTo("Release");
        Mockito.verify(checklistItemService).initializeItemsOfNewChecklist(CHECKLIST_ID, List.of("First step"));
    }

    @Test
    void should_save_checklist_and_create_initial_item_when_initial_label_is_given() {
        InitializeChecklistVo vo = initializeVo("First step");
        Checklist saved = new Checklist();
        saved.setChecklistId(CHECKLIST_ID);
        ChecklistItemDto initialItem = new ChecklistItemDto();
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRepository.saveAndFlush(Mockito.any(Checklist.class))).thenReturn(saved);
        when(checklistItemService.initialize(Mockito.any(InitializeChecklistItemVo.class))).thenReturn(initialItem);
        when(checklistDtoConverter.convert(Mockito.any(Checklist.class))).thenReturn(checklistDto);

        ChecklistDto result = checklistService.initializeChecklist(vo);

        assertThat(result).isSameAs(checklistDto);
        assertThat(result.getChecklistItems()).containsExactly(initialItem);
        ArgumentCaptor<Checklist> checklistCaptor = ArgumentCaptor.forClass(Checklist.class);
        ArgumentCaptor<InitializeChecklistItemVo> itemCaptor = ArgumentCaptor.forClass(InitializeChecklistItemVo.class);
        InOrder inOrder = Mockito.inOrder(checklistRepository, checklistItemService);
        inOrder.verify(checklistRepository).saveAndFlush(checklistCaptor.capture());
        inOrder.verify(checklistItemService).initialize(itemCaptor.capture());
        assertThat(checklistCaptor.getValue().getTaskId()).isEqualTo(TASK_ID);
        assertThat(checklistCaptor.getValue().getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(checklistCaptor.getValue().getTitle()).isEqualTo("Release");
        assertThat(itemCaptor.getValue().getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(itemCaptor.getValue().getLabel()).isEqualTo("First step");
    }

    @Test
    void should_save_checklist_without_items_when_initial_label_is_null() {
        InitializeChecklistVo vo = initializeVo(null);
        Checklist saved = new Checklist();
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRepository.saveAndFlush(Mockito.any(Checklist.class))).thenReturn(saved);
        when(checklistDtoConverter.convert(Mockito.any(Checklist.class))).thenReturn(checklistDto);

        ChecklistDto result = checklistService.initializeChecklist(vo);

        assertThat(result.getChecklistItems()).isNull();
        Mockito.verifyNoInteractions(checklistItemService);
    }

    @Test
    void should_passivize_active_checklist_with_new_passive_id() {
        Checklist checklist = new Checklist();
        when(checklistRetrieveService.retrieveEntity(CHECKLIST_ID)).thenReturn(checklist);
        when(passiveService.createUserActionPassive()).thenReturn("passive-1");

        String result = checklistService.passivizeChecklist(CHECKLIST_ID);

        assertThat(result).isEqualTo("passive-1");
        assertThat(checklist.getPassiveId()).isEqualTo("passive-1");
        Mockito.verify(checklistRepository).save(checklist);
    }

    @Test
    void should_not_create_passive_when_checklist_to_passivize_is_not_found() {
        when(checklistRetrieveService.retrieveEntity(CHECKLIST_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> checklistService.passivizeChecklist(CHECKLIST_ID))
                .isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(passiveService, checklistRepository);
    }

    @Test
    void should_update_title_and_return_saved_checklist_as_dto() {
        Checklist checklist = new Checklist();
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRetrieveService.retrieveEntity(CHECKLIST_ID)).thenReturn(checklist);
        when(checklistRepository.save(checklist)).thenReturn(checklist);
        when(checklistDtoConverter.convert(checklist)).thenReturn(checklistDto);

        ChecklistDto result = checklistService.updateChecklistTitle(CHECKLIST_ID, "Renamed");

        assertThat(result).isSameAs(checklistDto);
        assertThat(checklist.getTitle()).isEqualTo("Renamed");
    }

    @Test
    void should_not_save_when_checklist_to_rename_is_not_found() {
        when(checklistRetrieveService.retrieveEntity(CHECKLIST_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> checklistService.updateChecklistTitle(CHECKLIST_ID, "Renamed"))
                .isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(checklistRepository);
    }

    private InitializeChecklistVo initializeVo(String initialItemLabel) {
        InitializeChecklistVo vo = new InitializeChecklistVo();
        vo.setTaskId(TASK_ID);
        vo.setOwnerId(OWNER_ID);
        vo.setTitle("Release");
        vo.setInitialItemLabel(initialItemLabel);
        return vo;
    }
}
