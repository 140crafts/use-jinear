package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.entity.task.Checklist;
import co.jinear.core.model.entity.task.ChecklistItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ChecklistDtoConverterTest extends BaseTest {

    private ChecklistDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(ChecklistDtoConverter.class);
    }

    @Test
    void should_map_checklist_with_items() {
        Date createdDate = new Date(1000L);
        ChecklistItem item = new ChecklistItem();
        item.setCreatedDate(createdDate);
        item.setPassiveId("item-passive");
        item.setChecklistItemId("item-1");
        item.setChecklistId("checklist-1");
        item.setLabel("Step");
        item.setIsChecked(true);
        Checklist checklist = new Checklist();
        checklist.setCreatedDate(createdDate);
        checklist.setPassiveId("passive-1");
        checklist.setChecklistId("checklist-1");
        checklist.setTaskId("task-1");
        checklist.setOwnerId("owner-1");
        checklist.setTitle("Release");
        checklist.setChecklistItems(Set.of(item));

        ChecklistDto result = converter.convert(checklist);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getChecklistId()).isEqualTo("checklist-1");
        assertThat(result.getTaskId()).isEqualTo("task-1");
        assertThat(result.getOwnerId()).isEqualTo("owner-1");
        assertThat(result.getTitle()).isEqualTo("Release");
        assertThat(result.getChecklistItems()).hasSize(1);
        ChecklistItemDto itemDto = result.getChecklistItems().iterator().next();
        assertThat(itemDto.getCreatedDate()).isEqualTo(createdDate);
        assertThat(itemDto.getPassiveId()).isEqualTo("item-passive");
        assertThat(itemDto.getChecklistItemId()).isEqualTo("item-1");
        assertThat(itemDto.getChecklistId()).isEqualTo("checklist-1");
        assertThat(itemDto.getLabel()).isEqualTo("Step");
        assertThat(itemDto.getIsChecked()).isTrue();
    }

    @Test
    void should_map_null_items_to_null() {
        Checklist checklist = new Checklist();
        checklist.setChecklistId("checklist-1");

        ChecklistDto result = converter.convert(checklist);

        assertThat(result.getChecklistItems()).isNull();
    }

    @Test
    void should_map_null_to_null() {
        ChecklistDto convertedNullChecklist = converter.convert(null);

        assertThat(convertedNullChecklist).isNull();
    }
}
