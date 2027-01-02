package co.jinear.core.service.task.checklist;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.ChecklistItemDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.entity.task.ChecklistItem;
import co.jinear.core.model.vo.task.InitializeChecklistItemVo;
import co.jinear.core.repository.task.ChecklistItemRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Optional;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class ChecklistItemServiceTest extends BaseTest {

    private static final String ITEM_ID = "item-1";

    @Mock
    private ChecklistItemRepository checklistItemRepository;
    @Mock
    private ChecklistItemDtoConverter checklistItemDtoConverter;
    @Mock
    private PassiveService passiveService;

    private ChecklistItemService checklistItemService;

    @BeforeEach
    void setUp() {
        checklistItemService = new ChecklistItemService(checklistItemRepository, checklistItemDtoConverter, passiveService);
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_save_unchecked_items_of_new_checklist_with_increasing_created_dates() {
        checklistItemService.initializeItemsOfNewChecklist("checklist-1", List.of("First", "Second", "Third"));

        ArgumentCaptor<List<ChecklistItem>> captor = ArgumentCaptor.forClass(List.class);
        Mockito.verify(checklistItemRepository).saveAll(captor.capture());
        List<ChecklistItem> items = captor.getValue();
        assertThat(items).extracting(ChecklistItem::getLabel).containsExactly("First", "Second", "Third");
        assertThat(items).allSatisfy(item -> {
            assertThat(item.getChecklistId()).isEqualTo("checklist-1");
            assertThat(item.getIsChecked()).isFalse();
        });
        assertThat(items).extracting(ChecklistItem::getCreatedDate).isSortedAccordingTo(Date::compareTo).doesNotHaveDuplicates();
    }

    @Test
    void should_save_unchecked_item_when_initializing() {
        InitializeChecklistItemVo vo = new InitializeChecklistItemVo();
        vo.setChecklistId("checklist-1");
        vo.setLabel("Write notes");
        ChecklistItem saved = new ChecklistItem();
        ChecklistItemDto itemDto = new ChecklistItemDto();
        when(checklistItemRepository.save(Mockito.any(ChecklistItem.class))).thenReturn(saved);
        when(checklistItemDtoConverter.convert(saved)).thenReturn(itemDto);

        ChecklistItemDto result = checklistItemService.initialize(vo);

        assertThat(result).isSameAs(itemDto);
        ArgumentCaptor<ChecklistItem> captor = ArgumentCaptor.forClass(ChecklistItem.class);
        Mockito.verify(checklistItemRepository).save(captor.capture());
        assertThat(captor.getValue().getChecklistId()).isEqualTo("checklist-1");
        assertThat(captor.getValue().getLabel()).isEqualTo("Write notes");
        assertThat(captor.getValue().getIsChecked()).isFalse();
    }

    @Test
    void should_update_checked_state_through_repository() {
        checklistItemService.updateCheckState(ITEM_ID, true);

        Mockito.verify(checklistItemRepository).updateChecked(ITEM_ID, true);
    }

    @Test
    void should_update_label_through_repository() {
        checklistItemService.updateLabel(ITEM_ID, "New label");

        Mockito.verify(checklistItemRepository).updateLabel(ITEM_ID, "New label");
    }

    @Test
    void should_passivize_active_item_with_new_passive_id() {
        ChecklistItem checklistItem = new ChecklistItem();
        when(passiveService.createUserActionPassive()).thenReturn("passive-1");
        when(checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull(ITEM_ID)).thenReturn(Optional.of(checklistItem));

        String result = checklistItemService.passivizeChecklistItem(ITEM_ID);

        assertThat(result).isEqualTo("passive-1");
        assertThat(checklistItem.getPassiveId()).isEqualTo("passive-1");
        Mockito.verify(checklistItemRepository).save(checklistItem);
    }

    @Test
    void should_throw_exception_when_item_to_passivize_is_not_found() {
        when(passiveService.createUserActionPassive()).thenReturn("passive-1");
        when(checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull(ITEM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistItemService.passivizeChecklistItem(ITEM_ID))
                .isInstanceOf(NotFoundException.class);

        Mockito.verify(checklistItemRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void should_retrieve_active_item_as_dto() {
        ChecklistItem checklistItem = new ChecklistItem();
        ChecklistItemDto itemDto = new ChecklistItemDto();
        when(checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull(ITEM_ID)).thenReturn(Optional.of(checklistItem));
        when(checklistItemDtoConverter.convert(checklistItem)).thenReturn(itemDto);

        ChecklistItemDto result = checklistItemService.retrieve(ITEM_ID);

        assertThat(result).isSameAs(itemDto);
    }

    @Test
    void should_throw_exception_when_item_is_not_found() {
        when(checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull(ITEM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistItemService.retrieve(ITEM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_item_including_passive() {
        ChecklistItem checklistItem = new ChecklistItem();
        ChecklistItemDto itemDto = new ChecklistItemDto();
        when(checklistItemRepository.findByChecklistItemId(ITEM_ID)).thenReturn(Optional.of(checklistItem));
        when(checklistItemDtoConverter.convert(checklistItem)).thenReturn(itemDto);

        ChecklistItemDto result = checklistItemService.retrieveIncludingPassive(ITEM_ID);

        assertThat(result).isSameAs(itemDto);
    }

    @Test
    void should_throw_exception_when_item_including_passive_is_not_found() {
        when(checklistItemRepository.findByChecklistItemId(ITEM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistItemService.retrieveIncludingPassive(ITEM_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_item_entity() {
        ChecklistItem checklistItem = new ChecklistItem();
        when(checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull(ITEM_ID)).thenReturn(Optional.of(checklistItem));

        ChecklistItem result = checklistItemService.retrieveEntity(ITEM_ID);

        assertThat(result).isSameAs(checklistItem);
    }

    @Test
    void should_throw_exception_when_item_entity_is_not_found() {
        when(checklistItemRepository.findByChecklistItemIdAndPassiveIdIsNull(ITEM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checklistItemService.retrieveEntity(ITEM_ID))
                .isInstanceOf(NotFoundException.class);
    }
}
