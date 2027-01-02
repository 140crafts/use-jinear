package co.jinear.core.converter.task;

import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TaskInitializeVoConverter {

    @Mapping(target = "duplicatedFromTaskId", ignore = true)
    TaskInitializeVo map(TaskInitializeRequest taskInitializeRequest);
}
