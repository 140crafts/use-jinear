package co.jinear.core.converter.task.customfield;

import co.jinear.core.model.request.task.customfield.TaskCustomFieldInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldUpdateRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TaskCustomFieldVoConverter {

    TaskCustomFieldInitializeVo map(TaskCustomFieldInitializeRequest taskCustomFieldInitializeRequest, String workspaceId, String projectId);

    TaskCustomFieldUpdateVo map(TaskCustomFieldUpdateRequest taskCustomFieldUpdateRequest, String taskCustomFieldId);

    TaskCustomFieldOptionVo map(TaskCustomFieldOptionRequest taskCustomFieldOptionRequest);

    TaskCustomFieldValueVo map(TaskCustomFieldValueRequest taskCustomFieldValueRequest, String taskCustomFieldId);

    TaskCustomFieldValueVo map(TaskInitializeCustomFieldValueRequest taskInitializeCustomFieldValueRequest);

    List<TaskCustomFieldValueVo> mapAll(List<TaskInitializeCustomFieldValueRequest> taskInitializeCustomFieldValueRequests);
}
