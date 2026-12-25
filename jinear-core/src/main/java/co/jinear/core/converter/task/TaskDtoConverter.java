package co.jinear.core.converter.task;

import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldValueDtoConverter;
import co.jinear.core.converter.team.TeamDtoConverter;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.task.UpdateTaskWorkflowDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskRelation;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {
                TeamDtoConverter.class,
                AccessibleMediaDtoConverter.class,
                ProjectDtoConverter.class,
                PlainTaskBoardEntryDtoConverter.class,
                TaskCollaboratorDtoConverter.class,
                TaskCustomFieldValueDtoConverter.class,
                TaskUrlConverter.class
        })
public interface TaskDtoConverter {

    UpdateTaskWorkflowDto map(TaskDto taskDto, String remindersPassiveId);

    @Mapping(source = "owner.username.username", target = "owner.username")
    @Mapping(source = "assignedToAccount.username.username", target = "assignedToAccount.username")
    @Mapping(source = "workspace.username.username", target = "workspace.username")
    @Mapping(source = "team.workspace.username.username", target = "team.workspaceUsername")
    @Mapping(source = "owner.accountProfileMedia.media", target = "owner.profilePicture")
    @Mapping(source = "assignedToAccount.accountProfileMedia.media", target = "assignedToAccount.profilePicture")
    @Mapping(target = "url", ignore = true)
    @Mapping(source = "activeCustomFieldValues", target = "customFieldsWithValues")
    TaskDto map(Task task);

    @Mapping(source = "task.owner.username.username", target = "task.owner.username")
    @Mapping(source = "task.assignedToAccount.username.username", target = "task.assignedToAccount.username")
    @Mapping(source = "task.workspace.username.username", target = "task.workspace.username")
    @Mapping(source = "relatedTask.owner.username.username", target = "relatedTask.owner.username")
    @Mapping(source = "relatedTask.assignedToAccount.username.username", target = "relatedTask.assignedToAccount.username")
    @Mapping(source = "relatedTask.workspace.username.username", target = "relatedTask.workspace.username")
    @Mapping(source = "task.owner.accountProfileMedia.media", target = "task.owner.profilePicture")
    @Mapping(source = "task.assignedToAccount.accountProfileMedia.media", target = "task.assignedToAccount.profilePicture")
    @Mapping(source = "relatedTask.owner.accountProfileMedia.media", target = "relatedTask.owner.profilePicture")
    @Mapping(source = "relatedTask.assignedToAccount.accountProfileMedia.media", target = "relatedTask.assignedToAccount.profilePicture")
    @Mapping(target = "task.url", ignore = true)
    @Mapping(target = "relatedTask.url", ignore = true)
    TaskRelationDto map(TaskRelation taskRelation);
}
