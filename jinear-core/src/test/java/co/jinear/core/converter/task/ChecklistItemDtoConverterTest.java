package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.entity.task.ChecklistItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class ChecklistItemDtoConverterTest extends BaseTest {

    private ChecklistItemDtoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(ChecklistItemDtoConverter.class);
    }

    @Test
    void should_map() {
        Date createdDate = new Date(1000L);
        Date lastUpdatedDate = new Date(2000L);
        ChecklistItem item = new ChecklistItem();
        item.setCreatedDate(createdDate);
        item.setLastUpdatedDate(lastUpdatedDate);
        item.setPassiveId("passive-1");
        item.setChecklistItemId("item-1");
        item.setChecklistId("checklist-1");
        item.setLabel("Step");
        item.setIsChecked(false);

        ChecklistItemDto result = converter.convert(item);

        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getLastUpdatedDate()).isEqualTo(lastUpdatedDate);
        assertThat(result.getPassiveId()).isEqualTo("passive-1");
        assertThat(result.getChecklistItemId()).isEqualTo("item-1");
        assertThat(result.getChecklistId()).isEqualTo("checklist-1");
        assertThat(result.getLabel()).isEqualTo("Step");
        assertThat(result.getIsChecked()).isFalse();
    }

    @Test
    void should_map_null_to_null() {
        ChecklistItemDto convertedNullChecklistItem = converter.convert(null);

        assertThat(convertedNullChecklistItem).isNull();
    }
}
