package co.jinear.core.converter.task;

import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Mapper(componentModel = "spring")
public abstract class TaskFilterRequestConverter {

    @Autowired
    protected ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    @Autowired
    protected TaskTagVoConverter taskTagVoConverter;

    @Mapping(target = "projectMemberMap", expression = "java(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships))")
    @Mapping(target = "taskTags", expression = "java(taskTagVoConverter.convert(taskFilterRequest.getTaskTags(), memberships))")
    public abstract TaskSearchFilterVo convert(TaskFilterRequest taskFilterRequest, List<ProjectMemberDto> memberships);
}
