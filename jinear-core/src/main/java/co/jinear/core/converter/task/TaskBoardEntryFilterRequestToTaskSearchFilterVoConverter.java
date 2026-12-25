package co.jinear.core.converter.task;

import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.request.task.TaskBoardEntryFilterRequest;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@Mapper(componentModel = "spring")
public abstract class TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter {

    @Autowired
    protected ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    @Mapping(target = "projectMemberMap", expression = "java(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships))")
    public abstract TaskSearchFilterVo convert(String taskBoardId, TaskBoardEntryFilterRequest taskBoardEntryFilterRequest, Integer page, List<ProjectMemberDto> memberships);

    @AfterMapping
    void afterMap(@MappingTarget TaskSearchFilterVo taskSearchFilterVo, String taskBoardId) {
        taskSearchFilterVo.setTaskboardIds(List.of(taskBoardId));
        taskSearchFilterVo.setSort(FilterSort.TASK_BOARD_ORDER);
    }
}
