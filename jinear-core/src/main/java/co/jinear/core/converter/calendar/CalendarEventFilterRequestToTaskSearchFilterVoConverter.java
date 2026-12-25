package co.jinear.core.converter.calendar;

import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.ZonedDateTime;
import java.util.List;

@Mapper(componentModel = "spring")
public abstract class CalendarEventFilterRequestToTaskSearchFilterVoConverter {

    @Autowired
    protected ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    @Mapping(target = "projectMemberMap", expression = "java(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships))")
    public abstract CalendarEventSearchFilterVo convert(CalendarEventFilterRequest calendarEventFilterRequest, List<ProjectMemberDto> memberships);


    @Mapping(target = "projectMemberMap", expression = "java(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships))")
    public abstract CalendarEventSearchFilterVo convert(String workspaceId, ZonedDateTime timespanStart, ZonedDateTime timespanEnd, List<ProjectMemberDto> memberships);
}
