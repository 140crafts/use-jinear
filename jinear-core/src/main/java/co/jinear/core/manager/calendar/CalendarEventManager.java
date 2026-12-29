package co.jinear.core.manager.calendar;

import co.jinear.core.converter.calendar.CalendarEventFilterRequestToTaskSearchFilterVoConverter;
import co.jinear.core.converter.calendar.CalendarEventsToICalConverter;
import co.jinear.core.converter.calendar.TaskDtoToCalendarEventDtoMapper;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.calendar.CalendarEventDto;
import co.jinear.core.model.dto.calendar.CalendarShareKeyDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.calendar.CalendarEventListingResponse;
import co.jinear.core.model.response.calendar.CalendarShareableKeyResponse;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.calendar.CalendarExternalEventRetrieveService;
import co.jinear.core.service.calendar.CalendarShareKeyService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskListingService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.board.TaskBoardListingService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.*;

import static co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS;

@Slf4j
@Service
@RequiredArgsConstructor
public class CalendarEventManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final CalendarEventFilterRequestToTaskSearchFilterVoConverter calendarEventFilterRequestToTaskSearchFilterVoConverter;
    private final TaskListingService taskListingService;
    private final TaskDtoToCalendarEventDtoMapper taskDtoToCalendarEventDtoMapper;
    private final CalendarExternalEventRetrieveService calendarExternalEventRetrieveService;
    private final CalendarShareKeyService calendarShareKeyService;
    private final CalendarEventsToICalConverter calendarEventsToICalConverter;
    private final TaskBoardListingService taskBoardListingService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    public CalendarEventListingResponse filterCalendarEvents(CalendarEventFilterRequest calendarEventFilterRequest) {
        String currentAccount = sessionInfoService.currentAccountId();
        validateWorkspaceAccess(currentAccount, calendarEventFilterRequest.getWorkspaceId());
        validateProjectIdListHasNoBlankElement(calendarEventFilterRequest);

        List<ProjectMemberDto> memberships = retrieveMemberships(calendarEventFilterRequest, currentAccount);
        validateAccountMembershipsInRequestedProjects(calendarEventFilterRequest, memberships);
        validateProjectTaskVisibilityAndMemberRoleForAll(memberships);
        validateAccountMembershipsInRequestedBoardIds(calendarEventFilterRequest, memberships);

        CalendarEventSearchFilterVo calendarEventSearchFilterVo = calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(calendarEventFilterRequest, memberships);

        List<CalendarEventDto> all = new ArrayList<>();
        List<CalendarEventDto> taskCalendarEventDtos = retrieveTaskCalendarEventsWithRelationsHiddenFromAccountMasked(currentAccount, memberships, calendarEventSearchFilterVo);
        List<CalendarEventDto> externalCalendarOriginatedEvents = calendarExternalEventRetrieveService.retrieveExternalCalendarTasks(currentAccount, calendarEventSearchFilterVo);
        all.addAll(taskCalendarEventDtos);
        all.addAll(externalCalendarOriginatedEvents);

        CalendarEventListingResponse calendarEventListingResponse = new CalendarEventListingResponse();
        calendarEventListingResponse.setCalendarEventDtoList(all);
        return calendarEventListingResponse;
    }

    public CalendarShareableKeyResponse retrieveShareableKey(String workspaceId) {
        String currentAccount = sessionInfoService.currentAccountId();
        validateWorkspaceAccess(currentAccount, workspaceId);
        log.info("Retrieve shareable key has started. currentAccount: {}, workspaceId: {}", currentAccount, workspaceId);
        CalendarShareKeyDto calendarShareKeyDto = calendarShareKeyService.retrieveShareableKey(currentAccount, workspaceId);
        return mapResponse(calendarShareKeyDto);
    }

    public String exportWorkspaceCalendarEvents(String shareableKey) {
        CalendarShareKeyDto calendarShareKeyDto = calendarShareKeyService.retrieveShareableKey(shareableKey);
        validateWorkspaceAccess(calendarShareKeyDto.getAccountId(), calendarShareKeyDto.getWorkspaceId());
        log.info("Export ics has started. calendarShareKeyDto: {}", calendarShareKeyDto);

        String currentAccount = calendarShareKeyDto.getAccountId();
        String workspaceId = calendarShareKeyDto.getWorkspaceId();
        ZonedDateTime start = ZonedDateTime.now().minusYears(1);
        ZonedDateTime end = ZonedDateTime.now().plusYears(1);

        List<ProjectMemberDto> memberships = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(currentAccount, workspaceId);
        validateProjectTaskVisibilityAndMemberRoleForAll(memberships);
        CalendarEventSearchFilterVo calendarEventSearchFilterVo = calendarEventFilterRequestToTaskSearchFilterVoConverter.convert(workspaceId, start, end, memberships);
        List<CalendarEventDto> taskCalendarEventDtos = retrieveTaskCalendarEventsWithRelationsHiddenFromAccountMasked(currentAccount, memberships, calendarEventSearchFilterVo);

        return calendarEventsToICalConverter.getICalendarString(workspaceId, taskCalendarEventDtos);
    }

    public BaseResponse refreshShareableKey(String workspaceId) {
        String currentAccount = sessionInfoService.currentAccountId();
        validateWorkspaceAccess(currentAccount, workspaceId);
        log.info("Refresh shareable key has started. currentAccount: {}, workspaceId: {}", currentAccount, workspaceId);
        calendarShareKeyService.refreshShareableKey(currentAccount, workspaceId);
        return new BaseResponse();
    }

    private List<CalendarEventDto> retrieveTaskCalendarEventsWithRelationsHiddenFromAccountMasked(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, TaskSearchFilterVo taskSearchFilterVo) {
        Page<TaskDto> taskDtoPage = taskListingService.filterTasks(taskSearchFilterVo);
        List<TaskDto> tasksWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(accountId, projectMembershipsOfAccount, taskDtoPage.getContent());
        return tasksWithHiddenRelationsMasked.stream()
                .map(taskDtoToCalendarEventDtoMapper::map)
                .toList();
    }

    private void validateWorkspaceAccess(String accountId, String workspaceId) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
    }

    private void validateProjectIdListHasNoBlankElement(CalendarEventFilterRequest calendarEventFilterRequest) {
        Optional.of(calendarEventFilterRequest)
                .map(CalendarEventFilterRequest::getProjectIdList)
                .map(Collection::stream)
                .filter(projectIdStream -> projectIdStream.anyMatch(StringUtils::isBlank))
                .ifPresent(projectIdStream -> {
                    throw new NotValidException();
                });
    }

    private List<ProjectMemberDto> retrieveMemberships(CalendarEventFilterRequest calendarEventFilterRequest, String currentAccount) {
        String workspaceId = calendarEventFilterRequest.getWorkspaceId();
        return Optional.of(calendarEventFilterRequest)
                .map(CalendarEventFilterRequest::getProjectIdList)
                .filter(projectIds -> !projectIds.isEmpty())
                .map(projectIds -> projectMemberRetrieveService.retrieveMemberships(workspaceId, currentAccount, projectIds))
                .orElseGet(() -> projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(currentAccount, workspaceId));

    }

    private void validateAccountMembershipsInRequestedProjects(CalendarEventFilterRequest calendarEventFilterRequest, List<ProjectMemberDto> memberships) {
        List<String> projectIdList = calendarEventFilterRequest.getProjectIdList();
        if (Objects.nonNull(projectIdList) && memberships.size() != projectIdList.size()) {
            throw new NoAccessException();
        }
    }

    private void validateProjectTaskVisibilityAndMemberRoleForAll(List<ProjectMemberDto> memberships) {
        memberships.forEach(this::validateProjectTaskVisibilityAndMemberRole);
    }

    private void validateProjectTaskVisibilityAndMemberRole(ProjectMemberDto projectMemberDto) {
        ProjectDto projectDto = projectMemberDto.getProject();
        ProjectMemberRoleType role = projectMemberDto.getRole();

        if (OWNER_ASSIGNEE_AND_ADMINS.equals(projectDto.getTaskVisibility()) && !List.of(ProjectMemberRoleType.ADMIN, ProjectMemberRoleType.MEMBER).contains(role)) {
            throw new NoAccessException();
        }
    }

    private void validateAccountMembershipsInRequestedBoardIds(CalendarEventFilterRequest calendarEventFilterRequest, List<ProjectMemberDto> memberships) {
        List<String> taskboardIds = calendarEventFilterRequest.getTaskboardIds();
        if (Objects.nonNull(taskboardIds) && !taskboardIds.isEmpty()){
            List<String> accountsProjectIds = memberships.stream().map(ProjectMemberDto::getProjectId).toList();
            long taskBoardsMatchesWithWorkspaceIdAndProjectIdCount = taskBoardListingService.countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(calendarEventFilterRequest.getWorkspaceId(), accountsProjectIds, taskboardIds);
            if (taskBoardsMatchesWithWorkspaceIdAndProjectIdCount != Long.valueOf(taskboardIds.size())) {
                throw new NoAccessException();
            }
        }
    }

    private CalendarShareableKeyResponse mapResponse(CalendarShareKeyDto calendarShareKeyDto) {
        CalendarShareableKeyResponse calendarShareableKeyResponse = new CalendarShareableKeyResponse();
        calendarShareableKeyResponse.setCalendarShareKeyDto(calendarShareKeyDto);
        return calendarShareableKeyResponse;
    }
}
