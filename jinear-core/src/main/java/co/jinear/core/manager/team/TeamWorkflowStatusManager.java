package co.jinear.core.manager.team;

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
import co.jinear.core.model.vo.team.workflow.InitializeTeamWorkflowStatusVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusActivityService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusRetrieveService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeamWorkflowStatusManager {

    private final TeamWorkflowStatusRetrieveService teamWorkflowStatusRetrieveService;
    private final TeamWorkflowStatusService teamWorkflowStatusService;
    private final TeamRetrieveService teamRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final TeamAccessValidator teamAccessValidator;
    private final ColorValidator colorValidator;
    private final TeamWorkflowStatusActivityService teamWorkflowStatusActivityService;

    public TeamWorkflowStatusListingResponse retrieveAllFromTeam(String teamId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        teamAccessValidator.validateTeamAccess(currentAccountId, teamId);
        log.info("Retrieve all team workflow statuses from team has started. currentAccountId: {}", currentAccountId);
        GroupedTeamWorkflowStatusListDto groupedTeamWorkflowStatusListDto = teamWorkflowStatusRetrieveService.retrieveAllGrouped(teamId);
        return mapResponse(groupedTeamWorkflowStatusListDto);
    }

    public BaseResponse initializeTeamWorkflowStatus(String teamId, InitializeTeamWorkflowStatusRequest initializeTeamWorkflowStatusRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        log.info("Initialize team workflow status has started. currentAccountId: {}", currentAccountId);
        TeamDto teamDto = teamRetrieveService.retrieveTeam(teamId);
        InitializeTeamWorkflowStatusVo initializeTeamWorkflowStatusVo = mapRequestToInitializeVo(initializeTeamWorkflowStatusRequest, teamDto);
        TeamWorkflowStatusDto teamWorkflowStatusDto = teamWorkflowStatusService.initializeTeamWorkflowStatus(initializeTeamWorkflowStatusVo);
        teamWorkflowStatusActivityService.initializeTeamWorkflowStatusInitializedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDto);
        return new BaseResponse();
    }

    public BaseResponse removeTeamWorkflowStatus(String teamId, String teamWorkflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeRemove = retrieveTeamWorkflowStatusAndValidateItIsInTeam(teamId, teamWorkflowStatusId);
        log.info("Remove team workflow status has started. currentAccountId: {}", currentAccountId);
        teamWorkflowStatusService.removeTeamWorkflowStatus(teamWorkflowStatusId, currentAccountId);
        teamWorkflowStatusActivityService.initializeTeamWorkflowStatusRemovedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDtoBeforeRemove);
        return new BaseResponse();
    }

    public BaseResponse changeTeamWorkflowStatusName(String teamId, String teamWorkflowStatusId, TeamWorkflowStatusNameChangeRequest teamWorkflowStatusNameChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange = retrieveTeamWorkflowStatusAndValidateItIsInTeam(teamId, teamWorkflowStatusId);
        log.info("Change team workflow status name has started. currentAccountId: {}", currentAccountId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange = teamWorkflowStatusService.changeTeamWorkflowStatusName(teamWorkflowStatusId, teamWorkflowStatusNameChangeRequest.getName());
        teamWorkflowStatusActivityService.initializeTeamWorkflowStatusNameChangedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse changeTeamWorkflowStatusIconAndIconColor(String teamId, String teamWorkflowStatusId, TeamWorkflowStatusIconAndIconColorChangeRequest teamWorkflowStatusIconAndIconColorChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoBeforeChange = retrieveTeamWorkflowStatusAndValidateItIsInTeam(teamId, teamWorkflowStatusId);
        colorValidator.validateHexColorIfPresent(teamWorkflowStatusIconAndIconColorChangeRequest.getIconColor());
        log.info("Change team workflow status icon and icon color has started. currentAccountId: {}", currentAccountId);
        TeamWorkflowStatusDto teamWorkflowStatusDtoAfterChange = teamWorkflowStatusService.changeTeamWorkflowStatusIconAndIconColor(teamWorkflowStatusId,
                teamWorkflowStatusIconAndIconColorChangeRequest.getIcon(),
                teamWorkflowStatusIconAndIconColorChangeRequest.getIconColor());
        teamWorkflowStatusActivityService.initializeTeamWorkflowStatusIconAndIconColorChangedActivities(currentAccountId, currentAccountSessionId, teamWorkflowStatusDtoBeforeChange, teamWorkflowStatusDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse changeOrder(String teamId, String teamWorkflowStatusId, String replaceWithTeamWorkflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        TeamWorkflowStatusDto teamWorkflowStatusDto = teamWorkflowStatusRetrieveService.retrieve(teamWorkflowStatusId);
        TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto = teamWorkflowStatusRetrieveService.retrieve(replaceWithTeamWorkflowStatusId);
        validateTeamWorkflowStatusesInSameTeamAndBothAreInGivenTeam(teamId, teamWorkflowStatusDto, replaceWithTeamWorkflowStatusDto);
        log.info("Change team workflow status order has started. currentAccountId: {}", currentAccountId);
        teamWorkflowStatusService.changeTeamWorkflowStatusOrder(teamWorkflowStatusId, replaceWithTeamWorkflowStatusId);
        teamWorkflowStatusActivityService.initializeTeamWorkflowStatusOrderChangedActivity(currentAccountId, currentAccountSessionId, teamWorkflowStatusDto.getWorkspaceId(), teamWorkflowStatusDto.getTeamId(), teamWorkflowStatusDto.getWorkflowStateGroup());
        return new BaseResponse();
    }

    public BaseResponse reorder(String teamId, TeamWorkflowStatusReorderRequest teamWorkflowStatusReorderRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        teamAccessValidator.validateTeamAdminAccess(currentAccountId, teamId);
        log.info("Reorder team workflow statuses has started. currentAccountId: {}, teamId: {}", currentAccountId, teamId);
        TeamDto teamDto = teamRetrieveService.retrieveTeam(teamId);
        teamWorkflowStatusService.reorderTeamWorkflowStatuses(teamDto.getWorkspaceId(),
                teamDto.getTeamId(),
                teamWorkflowStatusReorderRequest.getWorkflowStateGroup(),
                teamWorkflowStatusReorderRequest.getOrderedTeamWorkflowStatusIds());
        teamWorkflowStatusActivityService.initializeTeamWorkflowStatusOrderChangedActivity(currentAccountId, currentAccountSessionId, teamDto.getWorkspaceId(), teamDto.getTeamId(), teamWorkflowStatusReorderRequest.getWorkflowStateGroup());
        return new BaseResponse();
    }

    private TeamWorkflowStatusDto retrieveTeamWorkflowStatusAndValidateItIsInTeam(String teamId, String teamWorkflowStatusId) {
        TeamWorkflowStatusDto teamWorkflowStatusDto = teamWorkflowStatusRetrieveService.retrieve(teamWorkflowStatusId);
        if (!teamWorkflowStatusDto.getTeamId().equalsIgnoreCase(teamId)) {
            throw new NoAccessException();
        }
        return teamWorkflowStatusDto;
    }

    private void validateTeamWorkflowStatusesInSameTeamAndBothAreInGivenTeam(String teamId, TeamWorkflowStatusDto teamWorkflowStatusDto, TeamWorkflowStatusDto replaceWithTeamWorkflowStatusDto) {
        if (!teamWorkflowStatusDto.getTeamId().equalsIgnoreCase(replaceWithTeamWorkflowStatusDto.getTeamId())) {
            log.info("Workflow statuses are not in same team!");
            throw new NoAccessException();
        }
        if (!teamWorkflowStatusDto.getTeamId().equalsIgnoreCase(teamId)) {
            log.info("Workflow statuses are not in given team!");
            throw new NoAccessException();
        }
    }

    private InitializeTeamWorkflowStatusVo mapRequestToInitializeVo(InitializeTeamWorkflowStatusRequest initializeTeamWorkflowStatusRequest, TeamDto teamDto) {
        InitializeTeamWorkflowStatusVo initializeTeamWorkflowStatusVo = new InitializeTeamWorkflowStatusVo();
        initializeTeamWorkflowStatusVo.setTeamId(teamDto.getTeamId());
        initializeTeamWorkflowStatusVo.setWorkspaceId(teamDto.getWorkspaceId());
        initializeTeamWorkflowStatusVo.setWorkflowStateGroup(initializeTeamWorkflowStatusRequest.getWorkflowStateGroup());
        initializeTeamWorkflowStatusVo.setName(initializeTeamWorkflowStatusRequest.getName());
        return initializeTeamWorkflowStatusVo;
    }

    private TeamWorkflowStatusListingResponse mapResponse(GroupedTeamWorkflowStatusListDto groupedTeamWorkflowStatusListDto) {
        TeamWorkflowStatusListingResponse teamWorkflowStatusListingResponse = new TeamWorkflowStatusListingResponse();
        teamWorkflowStatusListingResponse.setGroupedTeamWorkflowStatusListDto(groupedTeamWorkflowStatusListDto);
        return teamWorkflowStatusListingResponse;
    }
}
