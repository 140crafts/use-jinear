package co.jinear.core.manager.workspace;

import co.jinear.core.converter.workspace.WorkspaceInitializeVoConverter;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.workspace.WorkspaceInitializeRequest;
import co.jinear.core.model.request.workspace.WorkspaceTitleUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import co.jinear.core.model.response.workspace.WorkspaceBaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceDisplayPreferenceResponse;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.media.MediaValidator;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.*;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceManager {

    private final WorkspaceInitializeService workspaceInitializeService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;
    private final WorkspaceRetrieveService workspaceRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final MediaRetrieveService mediaRetrieveService;
    private final WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceInitializeVoConverter workspaceInitializeVoConverter;
    private final MediaValidator mediaValidator;
    private final WorkspaceMediaService workspaceMediaService;
    private final EntityManager entityManager;
    private final WorkspaceUpdateService workspaceUpdateService;
    private final InstanceFlagService instanceFlagService;

    public WorkspaceBaseResponse initializeWorkspace(MultipartFile logo, WorkspaceInitializeRequest workspaceInitializeRequest) {
        instanceFlagService.validateFlagValueMatches(InstanceFlagType.WORKSPACE_INIT, Boolean.TRUE);
        log.info("Initialize workspace has started with request: {}", workspaceInitializeRequest);
        String accountId = sessionInfoService.currentAccountId();
        Optional.ofNullable(logo).ifPresent(mediaValidator::validateImageTypeAndSize);
        Optional.ofNullable(logo).ifPresent(mediaValidator::validateForSafeImage);
        WorkspaceDto workspaceDto = initializeWorkspace(workspaceInitializeRequest, accountId);
        setLogoIfPresents(logo, workspaceDto);
        return mapValues(workspaceDto);
    }

    public WorkspaceBaseResponse retrieveWorkspaceWithUsername(String workspaceUsername) {
        String currentAccountId = sessionInfoService.currentAccountIdInclAnonymous();
        log.info("Retrieve workspace by username has started. workspaceUsername: {}, currentAccountId: {}", workspaceUsername, currentAccountId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithUsername(workspaceUsername);
        workspaceValidator.validateHasAccess(currentAccountId, workspaceDto);
        mediaRetrieveService.retrieveProfilePictureOptional(workspaceDto.getWorkspaceId()).ifPresent(workspaceDto::setProfilePicture);
        return mapValues(workspaceDto);
    }

    public WorkspaceBaseResponse retrieveWorkspaceWithUsernameInternal(String workspaceUsername) {
        log.info("Retrieve workspace by username has started. workspaceUsername: {}", workspaceUsername);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithUsername(workspaceUsername);
        mediaRetrieveService.retrieveProfilePictureOptional(workspaceDto.getWorkspaceId()).ifPresent(workspaceDto::setProfilePicture);
        return mapValues(workspaceDto);
    }

    public WorkspaceBaseResponse retrieveWorkspaceWithId(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountIdInclAnonymous();
        log.info("Retrieve workspace by id has started. workspaceId: {}, currentAccountId: {}", workspaceId, currentAccountId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        workspaceValidator.validateHasAccess(currentAccountId, workspaceDto);
        mediaRetrieveService.retrieveProfilePictureOptional(workspaceDto.getWorkspaceId()).ifPresent(workspaceDto::setProfilePicture);
        return mapValues(workspaceDto);
    }

    public WorkspaceBaseResponse retrieveWorkspaceWithIdInternal(String workspaceId) {
        log.info("Retrieve workspace by id has started. workspaceId: {}", workspaceId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        mediaRetrieveService.retrieveProfilePictureOptional(workspaceDto.getWorkspaceId()).ifPresent(workspaceDto::setProfilePicture);
        return mapValues(workspaceDto);
    }

    public AccountWorkspacesResponse retrieveAccountWorkspacesInternal(String accountId) {
        log.info("Retrieve account workspaces has started. accountId: {}", accountId);
        List<DetailedWorkspaceMemberDto> workspaces = workspaceRetrieveService.retrieveAccountWorkspaces(accountId);
        AccountWorkspacesResponse response = new AccountWorkspacesResponse();
        response.setWorkspaces(workspaces);
        return response;
    }

    public WorkspaceDisplayPreferenceResponse updatePreferredWorkspace(String workspaceId) {
        String accountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        log.info("Update preferred workspace has started. workspaceId: {}, accountId: {}", workspaceId, accountId);
        workspaceDisplayPreferenceService.setAccountPreferredWorkspace(accountId, workspaceId);
        entityManager.clear();
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspace(accountId);
        return mapResponse(workspaceDisplayPreferenceDto);
    }

    public WorkspaceDisplayPreferenceResponse updatePreferredProject(String projectId) {
        String accountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(accountId, projectId);
        log.info("Update preferred project has started. projectId: {}, accountId: {}", projectId, accountId);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = workspaceDisplayPreferenceService.setAccountPreferredProjectId(accountId, projectId);
        return mapResponse(workspaceDisplayPreferenceDto);
    }

    public WorkspaceDisplayPreferenceResponse updatePreferredWorkspaceWithUsername(String workspaceUsername) {
        log.info("Update preferred workspace with username has started. workspaceUsername: {}", workspaceUsername);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithUsername(workspaceUsername);
        return updatePreferredWorkspace(workspaceDto.getWorkspaceId());
    }

    public WorkspaceDisplayPreferenceResponse updatePreferredProjectWithUsername(String workspaceUsername, String projectUsername) {
        log.info("Update preferred project with username has started. workspaceUsername: {}, projectUsername: {}", workspaceUsername, projectUsername);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithUsername(workspaceUsername);
        ProjectDto projectDto = projectRetrieveService.retrieveActiveProjectByUsername(projectUsername, workspaceDto.getWorkspaceId());
        return updatePreferredProject(projectDto.getProjectId());
    }

    public BaseResponse updateTitle(String workspaceId, WorkspaceTitleUpdateRequest workspaceTitleUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAdminAccess(currentAccountId, workspaceId);
        log.info("Update workspace title has started. currentAccountId: {}", currentAccountId);
        workspaceUpdateService.updateWorkspaceTitle(workspaceId, workspaceTitleUpdateRequest.getTitle());
        return new BaseResponse();
    }

    private WorkspaceDto initializeWorkspace(WorkspaceInitializeRequest workspaceInitializeRequest, String accountId) {
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        WorkspaceInitializeVo workspaceInitializeVo = workspaceInitializeVoConverter.map(workspaceInitializeRequest, accountId, currentAccountSessionId);
        workspaceInitializeVo.setAppendRandomStrOnCollision(Boolean.FALSE);
        setHandleIfNotProvided(workspaceInitializeVo);
        return workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);
    }

    private void setHandleIfNotProvided(WorkspaceInitializeVo workspaceInitializeVo) {
        String handle = Objects.isNull(workspaceInitializeVo.getHandle()) ?
                workspaceInitializeVo.getTitle().substring(0, Math.min(3, workspaceInitializeVo.getTitle().length())) :
                workspaceInitializeVo.getHandle();
        workspaceInitializeVo.setHandle(handle);
    }

    private WorkspaceBaseResponse mapValues(WorkspaceDto workspaceDto) {
        WorkspaceBaseResponse workspaceResponse = new WorkspaceBaseResponse();
        workspaceResponse.setWorkspace(workspaceDto);
        log.info("Initialize workspace has ended. workspaceResponse: {}", workspaceResponse);
        return workspaceResponse;
    }

    private void setLogoIfPresents(MultipartFile logo, WorkspaceDto workspaceDto) {
        Optional.ofNullable(logo)
                .map(file -> workspaceMediaService.changeProfilePicture(file, workspaceDto.getWorkspaceId()))
                .ifPresent(workspaceDto::setProfilePicture);
    }

    private WorkspaceDisplayPreferenceResponse mapResponse(WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto) {
        WorkspaceDisplayPreferenceResponse workspaceDisplayPreferenceResponse = new WorkspaceDisplayPreferenceResponse();
        workspaceDisplayPreferenceResponse.setWorkspaceDisplayPreferenceDto(workspaceDisplayPreferenceDto);
        return workspaceDisplayPreferenceResponse;
    }
}
