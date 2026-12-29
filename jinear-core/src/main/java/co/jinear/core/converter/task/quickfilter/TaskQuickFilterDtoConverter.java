package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.entity.task.TaskQuickFilter;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = TaskQuickFilterValueDtoConverter.class)
public interface TaskQuickFilterDtoConverter {

    @Mapping(source = "activeValues", target = "criteria")
    TaskQuickFilterDto convert(TaskQuickFilter taskQuickFilter);
}
