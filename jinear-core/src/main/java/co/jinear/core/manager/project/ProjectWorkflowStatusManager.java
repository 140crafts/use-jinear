package co.jinear.core.manager.project;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.workflow.GroupedProjectWorkflowStatusListDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.request.project.InitializeProjectWorkflowStatusRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusIconAndIconColorChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusNameChangeRequest;
import co.jinear.core.model.request.project.ProjectWorkflowStatusReorderRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.project.ProjectWorkflowStatusListingResponse;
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

    public ProjectWorkflowStatusListingResponse retrieveAllFromProject(String projectId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
        log.info("Retrieve all project workflow statuses from project has started. currentAccountId: {}", currentAccountId);
        GroupedProjectWorkflowStatusListDto groupedProjectWorkflowStatusListDto = projectWorkflowStatusRetrieveService.retrieveAllGrouped(projectId);
        return mapResponse(groupedProjectWorkflowStatusListDto);
    }

    public BaseResponse initializeProjectWorkflowStatus(String projectId, InitializeProjectWorkflowStatusRequest initializeProjectWorkflowStatusRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        log.info("Initialize project workflow status has started. currentAccountId: {}", currentAccountId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = mapRequestToInitializeVo(initializeProjectWorkflowStatusRequest, projectDto);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = projectWorkflowStatusService.initializeProjectWorkflowStatus(initializeProjectWorkflowStatusVo);
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusInitializedActivity(currentAccountId, currentAccountSessionId, projectWorkflowStatusDto);
        return new BaseResponse();
    }

    public BaseResponse removeProjectWorkflowStatus(String projectId, String projectWorkflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeRemove = retrieveProjectWorkflowStatusAndValidateItIsInProject(projectId, projectWorkflowStatusId);
        log.info("Remove project workflow status has started. currentAccountId: {}", currentAccountId);
        projectWorkflowStatusService.removeProjectWorkflowStatus(projectWorkflowStatusId, currentAccountId);
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusRemovedActivity(currentAccountId, currentAccountSessionId, projectWorkflowStatusDtoBeforeRemove);
        return new BaseResponse();
    }

    public BaseResponse changeProjectWorkflowStatusName(String projectId, String projectWorkflowStatusId, ProjectWorkflowStatusNameChangeRequest projectWorkflowStatusNameChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = retrieveProjectWorkflowStatusAndValidateItIsInProject(projectId, projectWorkflowStatusId);
        log.info("Change project workflow status name has started. currentAccountId: {}", currentAccountId);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = projectWorkflowStatusService.changeProjectWorkflowStatusName(projectWorkflowStatusId, projectWorkflowStatusNameChangeRequest.getName());
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusNameChangedActivity(currentAccountId, currentAccountSessionId, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse changeProjectWorkflowStatusIconAndIconColor(String projectId, String projectWorkflowStatusId, ProjectWorkflowStatusIconAndIconColorChangeRequest projectWorkflowStatusIconAndIconColorChangeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoBeforeChange = retrieveProjectWorkflowStatusAndValidateItIsInProject(projectId, projectWorkflowStatusId);
        colorValidator.validateHexColorIfPresent(projectWorkflowStatusIconAndIconColorChangeRequest.getIconColor());
        log.info("Change project workflow status icon and icon color has started. currentAccountId: {}", currentAccountId);
        ProjectWorkflowStatusDto projectWorkflowStatusDtoAfterChange = projectWorkflowStatusService.changeProjectWorkflowStatusIconAndIconColor(projectWorkflowStatusId,
                projectWorkflowStatusIconAndIconColorChangeRequest.getIcon(),
                projectWorkflowStatusIconAndIconColorChangeRequest.getIconColor());
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusIconAndIconColorChangedActivities(currentAccountId, currentAccountSessionId, projectWorkflowStatusDtoBeforeChange, projectWorkflowStatusDtoAfterChange);
        return new BaseResponse();
    }

    public BaseResponse changeOrder(String projectId, String projectWorkflowStatusId, String replaceWithProjectWorkflowStatusId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        ProjectWorkflowStatusDto projectWorkflowStatusDto = projectWorkflowStatusRetrieveService.retrieve(projectWorkflowStatusId);
        ProjectWorkflowStatusDto replaceWithProjectWorkflowStatusDto = projectWorkflowStatusRetrieveService.retrieve(replaceWithProjectWorkflowStatusId);
        validateProjectWorkflowStatusesInSameProjectAndBothAreInGivenProject(projectId, projectWorkflowStatusDto, replaceWithProjectWorkflowStatusDto);
        log.info("Change project workflow status order has started. currentAccountId: {}", currentAccountId);
        projectWorkflowStatusService.changeProjectWorkflowStatusOrder(projectWorkflowStatusId, replaceWithProjectWorkflowStatusId);
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusOrderChangedActivity(currentAccountId, currentAccountSessionId, projectWorkflowStatusDto.getWorkspaceId(), projectWorkflowStatusDto.getProjectId(), projectWorkflowStatusDto.getWorkflowStateGroup());
        return new BaseResponse();
    }

    public BaseResponse reorder(String projectId, ProjectWorkflowStatusReorderRequest projectWorkflowStatusReorderRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        log.info("Reorder project workflow statuses has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        projectWorkflowStatusService.reorderProjectWorkflowStatuses(projectDto.getWorkspaceId(),
                projectDto.getProjectId(),
                projectWorkflowStatusReorderRequest.getWorkflowStateGroup(),
                projectWorkflowStatusReorderRequest.getOrderedProjectWorkflowStatusIds());
        projectWorkflowStatusActivityService.initializeProjectWorkflowStatusOrderChangedActivity(currentAccountId, currentAccountSessionId, projectDto.getWorkspaceId(), projectDto.getProjectId(), projectWorkflowStatusReorderRequest.getWorkflowStateGroup());
        return new BaseResponse();
    }

    private ProjectWorkflowStatusDto retrieveProjectWorkflowStatusAndValidateItIsInProject(String projectId, String projectWorkflowStatusId) {
        ProjectWorkflowStatusDto projectWorkflowStatusDto = projectWorkflowStatusRetrieveService.retrieve(projectWorkflowStatusId);
        if (!projectWorkflowStatusDto.getProjectId().equalsIgnoreCase(projectId)) {
            throw new NoAccessException();
        }
        return projectWorkflowStatusDto;
    }

    private void validateProjectWorkflowStatusesInSameProjectAndBothAreInGivenProject(String projectId, ProjectWorkflowStatusDto projectWorkflowStatusDto, ProjectWorkflowStatusDto replaceWithProjectWorkflowStatusDto) {
        if (!projectWorkflowStatusDto.getProjectId().equalsIgnoreCase(replaceWithProjectWorkflowStatusDto.getProjectId())) {
            log.info("Workflow statuses are not in same project!");
            throw new NoAccessException();
        }
        if (!projectWorkflowStatusDto.getProjectId().equalsIgnoreCase(projectId)) {
            log.info("Workflow statuses are not in given project!");
            throw new NoAccessException();
        }
    }

    private InitializeProjectWorkflowStatusVo mapRequestToInitializeVo(InitializeProjectWorkflowStatusRequest initializeProjectWorkflowStatusRequest, ProjectDto projectDto) {
        InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo = new InitializeProjectWorkflowStatusVo();
        initializeProjectWorkflowStatusVo.setProjectId(projectDto.getProjectId());
        initializeProjectWorkflowStatusVo.setWorkspaceId(projectDto.getWorkspaceId());
        initializeProjectWorkflowStatusVo.setWorkflowStateGroup(initializeProjectWorkflowStatusRequest.getWorkflowStateGroup());
        initializeProjectWorkflowStatusVo.setName(initializeProjectWorkflowStatusRequest.getName());
        return initializeProjectWorkflowStatusVo;
    }

    private ProjectWorkflowStatusListingResponse mapResponse(GroupedProjectWorkflowStatusListDto groupedProjectWorkflowStatusListDto) {
        ProjectWorkflowStatusListingResponse projectWorkflowStatusListingResponse = new ProjectWorkflowStatusListingResponse();
        projectWorkflowStatusListingResponse.setGroupedProjectWorkflowStatusListDto(groupedProjectWorkflowStatusListDto);
        return projectWorkflowStatusListingResponse;
    }
}
