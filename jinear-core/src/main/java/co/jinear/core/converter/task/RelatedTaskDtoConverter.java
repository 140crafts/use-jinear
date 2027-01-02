package co.jinear.core.converter.task;

import co.jinear.core.converter.media.AccessibleMediaDtoConverter;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.entity.task.Task;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring",
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {
                ProjectDtoConverter.class,
                AccessibleMediaDtoConverter.class,
                TaskUrlConverter.class
        })
public interface RelatedTaskDtoConverter {

    @Mapping(source = "owner.username.username", target = "owner.username")
    @Mapping(source = "assignedToAccount.username.username", target = "assignedToAccount.username")
    @Mapping(source = "workspace.username.username", target = "workspace.username")
    @Mapping(source = "project.workspace.username.username", target = "project.workspaceUsername")
    @Mapping(source = "owner.accountProfileMedia.media", target = "owner.profilePicture")
    @Mapping(source = "assignedToAccount.accountProfileMedia.media", target = "assignedToAccount.profilePicture")
    @Mapping(target = "url", ignore = true)
    RelatedTaskDto map(Task task);
}
