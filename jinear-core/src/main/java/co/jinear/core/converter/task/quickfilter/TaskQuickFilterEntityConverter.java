package co.jinear.core.converter.task.quickfilter;

import co.jinear.core.model.entity.task.TaskQuickFilter;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TaskQuickFilterEntityConverter {

    @Mapping(source = "trimmedName", target = "name")
    @Mapping(constant = "USER_DEFINED", target = "quickFilterType")
    TaskQuickFilter convert(TaskQuickFilterInitializeVo taskQuickFilterInitializeVo, String trimmedName, Integer order);

    @Mapping(source = "quickFilterType", target = "quickFilterType")
    TaskQuickFilter convert(TaskQuickFilterType quickFilterType, String workspaceId, String projectId, Integer order);
}
