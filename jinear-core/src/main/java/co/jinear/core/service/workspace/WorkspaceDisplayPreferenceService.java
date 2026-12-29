package co.jinear.core.service.workspace;

import co.jinear.core.converter.workspace.WorkspaceDisplayPreferenceConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.workspace.WorkspaceDisplayPreference;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.repository.WorkspaceDisplayPreferenceRepository;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceDisplayPreferenceService {

    private final WorkspaceDisplayPreferenceRepository workspaceDisplayPreferenceRepository;
    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceDisplayPreferenceConverter workspaceDisplayPreferenceConverter;
    private final WorkspaceMemberRetrieveService workspaceMemberRetrieveService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final MediaRetrieveService mediaRetrieveService;

    public WorkspaceDisplayPreferenceDto retrieveAccountPreferredWorkspace(String accountId) {
        log.info("Retrieve account preferred workspace has started. accountId: {}", accountId);
        return retrieveEntityByAccountId(accountId)
                .map(workspaceDisplayPreferenceConverter::map)
                .map(this::retrieveAndSetWorkspaceMemberRole)
                .map(this::retrieveAndSetProjectMemberRole)
                .map(this::setProfilePicture)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<WorkspaceDisplayPreferenceDto> retrieveAccountPreferredWorkspaceOptional(String accountId) {
        log.info("Retrieve account preferred workspace has started. accountId: {}", accountId);
        return retrieveEntityByAccountId(accountId)
                .map(workspaceDisplayPreferenceConverter::map)
                .map(this::retrieveAndSetWorkspaceMemberRole)
                .map(this::retrieveAndSetProjectMemberRole)
                .map(this::setProfilePicture);
    }

    public void setAccountPreferredWorkspace(String accountId, String workspaceId) {
        log.info("Set account preferred workspace has started. accountId: {}, workspaceId: {}", accountId, workspaceId);
        WorkspaceDisplayPreference workspaceDisplayPreference = retrieveEntityByAccountId(accountId)
                .orElseGet(() -> initializeDefault(accountId, workspaceId));
        changeProjectIdIfWorkspaceHasChanged(workspaceDisplayPreference, workspaceId);
        workspaceDisplayPreference.setAccountId(accountId);
        workspaceDisplayPreference.setPreferredWorkspaceId(workspaceId);
        workspaceDisplayPreferenceRepository.saveAndFlush(workspaceDisplayPreference);
        log.info("Account preferred workspace has been set.");
    }

    public WorkspaceDisplayPreferenceDto setAccountPreferredProjectId(String accountId, String projectId) {
        log.info("Set account preferred projectId has started. accountId: {}, projectId: {}", accountId, projectId);
        WorkspaceDisplayPreference workspaceDisplayPreference = retrieveEntityByAccountId(accountId)
                .orElseThrow(NotFoundException::new);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        workspaceDisplayPreference.setPreferredWorkspaceId(projectDto.getWorkspaceId());
        workspaceDisplayPreference.setPreferredProjectId(projectId);
        WorkspaceDisplayPreference saved = workspaceDisplayPreferenceRepository.save(workspaceDisplayPreference);
        log.info("Account preferred project and workspace has been set.");
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = workspaceDisplayPreferenceConverter.map(saved);
        return retrieveAndSetWorkspaceMemberRole(workspaceDisplayPreferenceDto);
    }

    private Optional<WorkspaceDisplayPreference> retrieveEntityByAccountId(String accountId) {
        return workspaceDisplayPreferenceRepository.findByAccountIdAndPassiveIdIsNull(accountId);
    }

    private WorkspaceDisplayPreference initializeDefault(String accountId, String workspaceId) {
        WorkspaceDisplayPreference workspaceDisplayPreference = new WorkspaceDisplayPreference();
        workspaceDisplayPreference.setAccountId(accountId);
        workspaceDisplayPreference.setPreferredWorkspaceId(workspaceId);
        return workspaceDisplayPreference;
    }

    private void changeProjectIdIfWorkspaceHasChanged(WorkspaceDisplayPreference workspaceDisplayPreference, String workspaceId) {
        if (!workspaceDisplayPreference.getPreferredWorkspaceId().equals(workspaceId)) {
            log.info("Preferred workspace is different from current one. Retrieve and set account's first project in this workspace as preferred project if present.");
            projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(workspaceDisplayPreference.getAccountId(), workspaceId)
                    .stream()
                    .findFirst()
                    .map(ProjectMemberDto::getProjectId)
                    .ifPresent(workspaceDisplayPreference::setPreferredProjectId);
        }
    }

    private WorkspaceDisplayPreferenceDto retrieveAndSetWorkspaceMemberRole(WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto) {
        WorkspaceAccountRoleType workspaceAccountRoleType = workspaceMemberRetrieveService.retrieveAccountWorkspaceRole(workspaceDisplayPreferenceDto.getAccountId(), workspaceDisplayPreferenceDto.getPreferredWorkspaceId());
        workspaceDisplayPreferenceDto.setWorkspaceRole(workspaceAccountRoleType);
        return workspaceDisplayPreferenceDto;
    }

    private WorkspaceDisplayPreferenceDto retrieveAndSetProjectMemberRole(WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto) {
        projectMemberRetrieveService.retrieveOptional(workspaceDisplayPreferenceDto.getAccountId(), workspaceDisplayPreferenceDto.getPreferredProjectId())
                .map(ProjectMemberDto::getRole)
                .ifPresent(workspaceDisplayPreferenceDto::setProjectRole);
        return workspaceDisplayPreferenceDto;
    }

    private WorkspaceDisplayPreferenceDto setProfilePicture(WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto) {
        WorkspaceDto workspace = workspaceDisplayPreferenceDto.getWorkspace();
        mediaRetrieveService.retrieveProfilePictureOptional(workspaceDisplayPreferenceDto.getPreferredWorkspaceId())
                .ifPresent(workspace::setProfilePicture);
        workspaceDisplayPreferenceDto.setWorkspace(workspace);
        return workspaceDisplayPreferenceDto;
    }
}
