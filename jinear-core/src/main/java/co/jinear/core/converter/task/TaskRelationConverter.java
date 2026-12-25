package co.jinear.core.converter.task;

import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = {ProjectDtoConverter.class, AccessibleMediaDtoConverter.class})
public interface TaskRelationConverter {

    @Mapping(source = "relation",target = "relationType")
    TaskRelation map(TaskRelationInitializeVo taskRelationInitializeVo);

    @Mapping(source = "task.owner.username.username",target = "task.owner.username")
    @Mapping(source = "task.assignedToAccount.username.username",target = "task.assignedToAccount.username")
    @Mapping(source = "task.workspace.username.username",target = "task.workspace.username")
    @Mapping(source = "relatedTask.owner.username.username",target = "relatedTask.owner.username")
    @Mapping(source = "relatedTask.assignedToAccount.username.username",target = "relatedTask.assignedToAccount.username")
    @Mapping(source = "relatedTask.workspace.username.username",target = "relatedTask.workspace.username")
    @Mapping(source = "task.owner.accountProfileMedia.media", target = "task.owner.profilePicture")
    @Mapping(source = "task.assignedToAccount.accountProfileMedia.media", target = "task.assignedToAccount.profilePicture")
    @Mapping(source = "relatedTask.owner.accountProfileMedia.media", target = "relatedTask.owner.profilePicture")
    @Mapping(source = "relatedTask.assignedToAccount.accountProfileMedia.media", target = "relatedTask.assignedToAccount.profilePicture")
    TaskRelationDto map(TaskRelation taskRelation);
}
