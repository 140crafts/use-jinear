package co.jinear.core.manager.project;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.workflow.GroupedTeamWorkflowStatusListDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.request.team.InitializeTeamWorkflowStatusRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.team.TeamWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.team.TeamWorkflowStatusListingResponse;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusActivityService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectWorkflowStatusManager {

    private final ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    private final ProjectWorkflowStatusService projectWorkflowStatusService;
    private final ProjectRetrieveService projectRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final ProjectAccessValidator projectAccessValidator;
    private final ColorValidator colorValidator;
    private final ProjectWorkflowStatusActivityService projectWorkflowStatusActivityService;

    public TeamWorkflowStatusListingResponse retrieveAllFromProject(String teamId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, teamId);
        log.info("Retrieve all project workflow statuses from project has started. currentAccountId: {}", currentAccountId);
        GroupedTeamWorkflowStatusListDto groupedTeamWorkflowStatusListDto = projectWorkflowStatusRetrieveService.retrieveAllGrouped(teamId);
        return mapResponse(groupedTeamWorkflowStatusListDto);
    }

    public BaseResponse initializeProjectWorkflowStatus(String teamId, InitializeTeamWorkflowStatusRequest initializeTeamWorkflowStatusRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        log.info("Initialize project workflow status has started. currentAccountId: {}", currentAccountId);
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = mapRequestToInitializeVo(initializeTeamWorkflowStatusRequest, teamDto);
        TeamWorkflowStatusDto teamWorkflowStatusDto = projectWorkflowStatusService.initializeProjectWorkflowStatus(initializeProjectWorkflowStatusVo);
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusInitializedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDto);
        return new BaseResponse();
    }

    public BaseResponse removeProjectWorkflowStatus(String teamId, String teamWorkflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeRemove = retrieveProjectWorkflowStatusAndValidateItIsInProject(teamId, teamWorkflowStatusId);
        log.info("Remove project workflow status has started. currentAccountId: {}", currentAccountId);
        projectWorkflowStatusService.removeProjectWorkflowStatus(teamWorkflowStatusId, currentAccountId);
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusRemovedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDtoBeforeRemove);
        return new BaseResponse();
    }

    public BaseResponse changeProjectWorkflowStatusName(String teamId, String teamWorkflowStatusId, TeamWorkflowStatusNameChangeRequest teamWorkflowStatusNameChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange = retrieveProjectWorkflowStatusAndValidateItIsInProject(teamId, teamWorkflowStatusId);
        log.info("Change project workflow status name has started. currentAccountId: {}", currentAccountId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange = projectWorkflowStatusService.changeProjectWorkflowStatusName(teamWorkflowStatusId, teamWorkflowStatusNameChangeRequest.getName());
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusNameChangedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse changeProjectWorkflowStatusIconAndIconColor(String teamId, String teamWorkflowStatusId, TeamWorkflowStatusIconAndIconColorChangeRequest teamWorkflowStatusIconAndIconColorChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange = retrieveProjectWorkflowStatusAndValidateItIsInProject(teamId, teamWorkflowStatusId);
        colorValidator.validateHexColorIfPresent(teamWorkflowStatusIconAndIconColorChangeRequest.getIconColor());
        log.info("Change project workflow status icon and icon color has started. currentAccountId: {}", currentAccountId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange = projectWorkflowStatusService.changeProjectWorkflowStatusIconAndIconColor(teamWorkflowStatusId,
                teamWorkflowStatusIconAndIconColorChangeRequest.getIcon(),
                teamWorkflowStatusIconAndIconColorChangeRequest.getIconColor());
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusIconAndIconColorChangedActivities(currentAccountId, currentAccountSessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse changeOrder(String teamId, String teamWorkflowStatusId, String replaceWithTeamWorkflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDto = projectWorkflowStatusRetrieveService.retrieve(teamWorkflowStatusId);
        TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto = projectWorkflowStatusRetrieveService.retrieve(replaceWithTeamWorkflowStatusId);
        validateProjectWorkflowStatusesInSameProjectAndBothAreInGivenProject(teamId, teamWorkflowStatusDto, replaceWithTeamWorkflowStatusDto);
        log.info("Change project workflow status order has started. currentAccountId: {}", currentAccountId);
        projectWorkflowStatusService.changeProjectWorkflowStatusOrder(teamWorkflowStatusId, replaceWithTeamWorkflowStatusId);
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusOrderChangedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDto.getWorkspaceId(), teamWorkflowStatusDto.getTeamId(), teamWorkflowStatusDto.getWorkflowStateGroup());
        return new BaseResponse();
    }

    public BaseResponse reorder(String teamId, TeamWorkflowStatusReorderRequest teamWorkflowStatusReorderRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, teamId);
        log.info("Reorder project workflow statuses has started. currentAccountId: {}, teamId: {}", currentAccountId, teamId);
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        projectWorkflowStatusService.reorderProjectWorkflowStatuses(teamDto.getWorkspaceId(),
                teamDto.getTeamId(),
                teamWorkflowStatusReorderRequest.getWorkflowStateGroup(),
                teamWorkflowStatusReorderRequest.getOrderedTeamWorkflowStatusIds());
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusOrderChangedActivity(currentAccountId, currentAccountSessionId, teamDto.getWorkspaceId(), teamDto.getTeamId(), teamWorkflowStatusReorderRequest.getWorkflowStateGroup());
        return new BaseResponse();
    }

    private TeamWorkflowStatusDto retrieveProjectWorkflowStatusAndValidateItIsInProject(String teamId, String teamWorkflowStatusId) {
        TeamWorkflowStatusDto teamWorkflowStatusDto = projectWorkflowStatusRetrieveService.retrieve(teamWorkflowStatusId);
        if (!teamWorkflowStatusDto.getTeamId().equalsIgnoreCase(teamId)) {
            throw new NoAccessException();
        }
        return teamWorkflowStatusDto;
    }

    private void validateProjectWorkflowStatusesInSameProjectAndBothAreInGivenProject(String teamId, TeamWorkflowStatusDto teamWorkflowStatusDto, TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto) {
        if (!teamWorkflowStatusDto.getTeamId().equalsIgnoreCase(replaceWithTeamWorkflowStatusDto.getTeamId())) {
            log.info("Workflow statuses are not in same project!");
            throw new NoAccessException();
        }
        if (!teamWorkflowStatusDto.getTeamId().equalsIgnoreCase(teamId)) {
            log.info("Workflow statuses are not in given project!");
            throw new NoAccessException();
        }
    }

    private InitializeProjectWorkflowStatusVo mapRequestToInitializeVo(InitializeTeamWorkflowStatusRequest initializeTeamWorkflowStatusRequest, TeamDto teamDto) {
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = new InitializeProjectWorkflowStatusVo();
        initializeProjectWorkflowStatusVo.setTeamId(teamDto.getTeamId());
        initializeProjectWorkflowStatusVo.setWorkspaceId(teamDto.getWorkspaceId());
        initializeProjectWorkflowStatusVo.setWorkflowStateGroup(initializeTeamWorkflowStatusRequest.getWorkflowStateGroup());
        initializeProjectWorkflowStatusVo.setName(initializeTeamWorkflowStatusRequest.getName());
        return initializeProjectWorkflowStatusVo;
    }

    private TeamWorkflowStatusListingResponse mapResponse(GroupedTeamWorkflowStatusListDto groupedTeamWorkflowStatusListDto) {
        TeamWorkflowStatusListingResponse teamWorkflowStatusListingResponse = new TeamWorkflowStatusListingResponse();
        teamWorkflowStatusListingResponse.setGroupedTeamWorkflowStatusListDto(groupedTeamWorkflowStatusListDto);
        return teamWorkflowStatusListingResponse;
    }
}
