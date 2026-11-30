package co.jinear.core.converter.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.entity.task.TaskCustomField;
import co.jinear.core.model.entity.task.TaskCustomFieldOption;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TaskCustomFieldDtoConverter {

    @Mapping(target = "activeOptions", ignore = true)
    TaskCustomFieldDto map(TaskCustomField taskCustomField);

    TaskCustomFieldOptionDto map(TaskCustomFieldOption taskCustomFieldOption);
}
