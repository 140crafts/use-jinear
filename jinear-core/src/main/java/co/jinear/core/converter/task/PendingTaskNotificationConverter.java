package co.jinear.core.converter.task;

import co.jinear.core.model.dto.task.PendingTaskNotificationDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.PendingTaskNotification;
import co.jinear.core.model.vo.task.InitializePendingTaskNotificationVo;
import co.jinear.core.model.vo.task.NotifyTaskSubscribersVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PendingTaskNotificationConverter {

    PendingTaskNotification map(InitializePendingTaskNotificationVo initializePendingTaskNotificationVo);

    PendingTaskNotificationDto map(PendingTaskNotification pendingTaskNotification);

    @Mapping(target = "accountId", source = "accountId")
    @Mapping(target = "taskId", source = "notifyTaskSubscribersVo.taskDto.taskId")
    @Mapping(target = "workspaceActivityType", source = "notifyTaskSubscribersVo.workspaceActivityType")
    @Mapping(target = "customFieldName", source = "notifyTaskSubscribersVo.customFieldName")
    @Mapping(target = "performingAccountSessionId", source = "notifyTaskSubscribersVo.performingAccountSessionId")
    InitializePendingTaskNotificationVo mapToInitializeVo(String accountId, NotifyTaskSubscribersVo notifyTaskSubscribersVo);

    @Mapping(target = "taskDto", source = "taskDto")
    @Mapping(target = "workspaceActivityType", source = "pendingTaskNotificationDto.workspaceActivityType")
    @Mapping(target = "customFieldName", source = "pendingTaskNotificationDto.customFieldName")
    @Mapping(target = "performingAccountSessionId", source = "pendingTaskNotificationDto.performingAccountSessionId")
    NotifyTaskSubscribersVo mapToNotifyVo(PendingTaskNotificationDto pendingTaskNotificationDto, TaskDto taskDto);
}
