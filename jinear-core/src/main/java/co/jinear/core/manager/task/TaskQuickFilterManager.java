package co.jinear.core.manager.task;

import co.jinear.core.converter.task.quickfilter.TaskQuickFilterVoConverter;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterCriteriaRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterInitializeRequest;
import co.jinear.core.model.request.task.quickfilter.TaskQuickFilterNameUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.quickfilter.TaskQuickFilterListingResponse;
import co.jinear.core.model.response.task.quickfilter.TaskQuickFilterResponse;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterActivityService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterRetrieveService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskQuickFilterCriteriaValidator;
import co.jinear.core.validator.task.TaskQuickFilterTypeValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskQuickFilterManager {

    private final SessionInfoService sessionInfoService;
    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectAccessValidator projectAccessValidator;
    private final TaskQuickFilterCriteriaValidator taskQuickFilterCriteriaValidator;
    private final TaskQuickFilterTypeValidator taskQuickFilterTypeValidator;
    private final TaskQuickFilterRetrieveService taskQuickFilterRetrieveService;
    private final TaskQuickFilterService taskQuickFilterService;
    private final TaskQuickFilterVoConverter taskQuickFilterVoConverter;
    private final TaskQuickFilterActivityService taskQuickFilterActivityService;

    public TaskQuickFilterListingResponse retrieveQuickFiltersOfProjectInOrder(String projectId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
        log.info("Retrieve task quick filters of project has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        List<TaskQuickFilterDto> taskQuickFilterDtos = taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(projectId);
        return mapResponse(taskQuickFilterDtos);
    }

    public TaskQuickFilterResponse initializeQuickFilter(String projectId, TaskQuickFilterInitializeRequest taskQuickFilterInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        String workspaceId = projectDto.getWorkspaceId();
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(currentAccountId, workspaceId, projectId);
        log.info("Initialize task quick filter has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        TaskQuickFilterInitializeVo taskQuickFilterInitializeVo = taskQuickFilterVoConverter.map(taskQuickFilterInitializeRequest, workspaceId, projectId);
        taskQuickFilterCriteriaValidator.validateCriteriaForProject(taskQuickFilterInitializeVo.getCriteria(), workspaceId, projectId, currentAccountId);
        TaskQuickFilterDto taskQuickFilterDto = taskQuickFilterService.initialize(taskQuickFilterInitializeVo);
        taskQuickFilterActivityService.initializeTaskQuickFilterInitializedActivity(currentAccountId, currentAccountSessionId, taskQuickFilterDto);
        return mapResponse(taskQuickFilterDto);
    }

    public TaskQuickFilterResponse updateName(String taskQuickFilterId, TaskQuickFilterNameUpdateRequest taskQuickFilterNameUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskQuickFilterDto taskQuickFilterDto = retrieveAndValidateCanChange(currentAccountId, taskQuickFilterId);
        taskQuickFilterTypeValidator.validateIsUserDefined(taskQuickFilterDto.getQuickFilterType());
        log.info("Update task quick filter name has started. currentAccountId: {}, taskQuickFilterId: {}", currentAccountId, taskQuickFilterId);
        TaskQuickFilterDto updatedTaskQuickFilterDto = taskQuickFilterService.updateName(taskQuickFilterDto.getProjectId(), taskQuickFilterId, taskQuickFilterNameUpdateRequest.getName());
        taskQuickFilterActivityService.initializeTaskQuickFilterNameChangedActivity(currentAccountId, currentAccountSessionId, taskQuickFilterDto, updatedTaskQuickFilterDto);
        return mapResponse(updatedTaskQuickFilterDto);
    }

    public TaskQuickFilterResponse replaceCriteria(String taskQuickFilterId, TaskQuickFilterCriteriaRequest taskQuickFilterCriteriaRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskQuickFilterDto taskQuickFilterDto = retrieveAndValidateCanChange(currentAccountId, taskQuickFilterId);
        taskQuickFilterTypeValidator.validateIsUserDefined(taskQuickFilterDto.getQuickFilterType());
        String projectId = taskQuickFilterDto.getProjectId();
        log.info("Replace task quick filter criteria has started. currentAccountId: {}, taskQuickFilterId: {}", currentAccountId, taskQuickFilterId);
        TaskQuickFilterCriteriaVo criteria = taskQuickFilterVoConverter.map(taskQuickFilterCriteriaRequest);
        taskQuickFilterCriteriaValidator.validateCriteriaForProject(criteria, taskQuickFilterDto.getWorkspaceId(), projectId, currentAccountId);
        TaskQuickFilterDto updatedTaskQuickFilterDto = taskQuickFilterService.replaceCriteria(projectId, taskQuickFilterId, criteria, currentAccountId);
        taskQuickFilterActivityService.initializeTaskQuickFilterCriteriaChangedActivity(currentAccountId, currentAccountSessionId, updatedTaskQuickFilterDto);
        return mapResponse(updatedTaskQuickFilterDto);
    }

    public TaskQuickFilterResponse updateIsHidden(String taskQuickFilterId, Boolean isHidden) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskQuickFilterDto taskQuickFilterDto = retrieveAndValidateCanChange(currentAccountId, taskQuickFilterId);
        log.info("Update task quick filter is hidden has started. currentAccountId: {}, taskQuickFilterId: {}, isHidden: {}", currentAccountId, taskQuickFilterId, isHidden);
        TaskQuickFilterDto updatedTaskQuickFilterDto = taskQuickFilterService.updateIsHidden(taskQuickFilterDto.getProjectId(), taskQuickFilterId, isHidden);
        taskQuickFilterActivityService.initializeTaskQuickFilterIsHiddenChangedActivity(currentAccountId, currentAccountSessionId, taskQuickFilterDto, updatedTaskQuickFilterDto);
        return mapResponse(updatedTaskQuickFilterDto);
    }

    public BaseResponse changeOrder(String taskQuickFilterId, Integer newOrder) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskQuickFilterDto taskQuickFilterDto = retrieveAndValidateCanChange(currentAccountId, taskQuickFilterId);
        log.info("Change task quick filter order has started. currentAccountId: {}, taskQuickFilterId: {}, newOrder: {}", currentAccountId, taskQuickFilterId, newOrder);
        taskQuickFilterService.changeOrder(taskQuickFilterDto.getProjectId(), taskQuickFilterId, newOrder);
        taskQuickFilterActivityService.initializeTaskQuickFilterOrderChangedActivity(currentAccountId, currentAccountSessionId, taskQuickFilterDto, newOrder);
        return new BaseResponse();
    }

    public BaseResponse removeQuickFilter(String taskQuickFilterId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TaskQuickFilterDto taskQuickFilterDto = retrieveAndValidateCanChange(currentAccountId, taskQuickFilterId);
        taskQuickFilterTypeValidator.validateIsUserDefined(taskQuickFilterDto.getQuickFilterType());
        log.info("Remove task quick filter has started. currentAccountId: {}, taskQuickFilterId: {}", currentAccountId, taskQuickFilterId);
        taskQuickFilterService.removeAndCloseGapInOrder(taskQuickFilterDto.getProjectId(), taskQuickFilterId, currentAccountId);
        taskQuickFilterActivityService.initializeTaskQuickFilterRemovedActivity(currentAccountId, currentAccountSessionId, taskQuickFilterDto);
        return new BaseResponse();
    }

    private TaskQuickFilterDto retrieveAndValidateCanChange(String currentAccountId, String taskQuickFilterId) {
        TaskQuickFilterDto taskQuickFilterDto = taskQuickFilterRetrieveService.retrieve(taskQuickFilterId);
        projectAccessValidator.validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(currentAccountId, taskQuickFilterDto.getWorkspaceId(), taskQuickFilterDto.getProjectId());
        return taskQuickFilterDto;
    }

    private TaskQuickFilterListingResponse mapResponse(List<TaskQuickFilterDto> taskQuickFilterDtos) {
        TaskQuickFilterListingResponse taskQuickFilterListingResponse = new TaskQuickFilterListingResponse();
        taskQuickFilterListingResponse.setTaskQuickFilterDtoList(taskQuickFilterDtos);
        return taskQuickFilterListingResponse;
    }

    private TaskQuickFilterResponse mapResponse(TaskQuickFilterDto taskQuickFilterDto) {
        TaskQuickFilterResponse taskQuickFilterResponse = new TaskQuickFilterResponse();
        taskQuickFilterResponse.setTaskQuickFilterDto(taskQuickFilterDto);
        return taskQuickFilterResponse;
    }
}
