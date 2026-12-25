package co.jinear.core.validator.workspace;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.workspace.WorkspaceExceedsTierLimitsException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceInvitationListingService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import com.google.common.primitives.Longs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
@Slf4j
@RequiredArgsConstructor
public class WorkspaceTierValidator {

    private static final Long BASIC_TIER_MAX_MEMBER_COUNT = 2L;

    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceRetrieveService workspaceRetrieveService;
    private final WorkspaceMemberListingService workspaceMemberListingService;
    private final WorkspaceInvitationListingService workspaceInvitationListingService;

    public void validateWorkspaceTier(String workspaceId, WorkspaceTier workspaceTier) {
        log.info("Validate workspace tier has started. workspaceId: {}, workspaceTier: {}", workspaceId, workspaceTier);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        validateWorkspaceTier(workspaceDto, workspaceTier);
    }

    public void validateWorkspaceTier(WorkspaceDto workspaceDto, WorkspaceTier workspaceTier) {
        log.info("Validate workspace tier has started. workspaceId: {}, workspaceTier: {}", workspaceDto.getWorkspaceId(), workspaceTier);
        if (Objects.isNull(workspaceDto.getTier()) || !workspaceTier.equals(workspaceDto.getTier())) {
            throw new NoAccessException();
        }
    }

    public void validateWorkspaceCanAddMember(String workspaceId) {
        log.info("Validate workspace can add member has started. workspaceId: {}", workspaceId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        validateWorkspaceCanAddMember(workspaceDto);
    }

    public void validateWorkspaceHasFileUploadAccess(String workspaceId) {
        log.info("Validate workspace has file upload access has started. workspaceId: {}", workspaceId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        validateWorkspaceHasFileUploadAccess(workspaceDto);
    }

    public void validateWorkspaceHasFileUploadAccess(WorkspaceDto workspaceDto) {
        log.info("Validate workspace has file upload access has started. workspaceDto: {}", workspaceDto);
        if (WorkspaceTier.BASIC.equals(workspaceDto.getTier())) {
            throw new WorkspaceExceedsTierLimitsException();
        }
    }

    public void validateWorkspaceCanAddMember(WorkspaceDto workspaceDto) {
        log.info("Validate workspace can add member has started. workspaceDto: {}", workspaceDto);
        if (WorkspaceTier.BASIC.equals(workspaceDto.getTier())) {
            Optional.of(workspaceDto)
                    .map(WorkspaceDto::getWorkspaceId)
                    .map(this::retrieveActiveMemberAndInvitationCount)
                    .filter(workspaceMemberCount -> Longs.compare(BASIC_TIER_MAX_MEMBER_COUNT, workspaceMemberCount) > 0)
                    .orElseThrow(WorkspaceExceedsTierLimitsException::new);
        }
    }

    public void validateWorkspaceCanShareMaterialWithAnyoneWithLink(String workspaceId, MaterialAccessType materialAccessType) {
        if (MaterialAccessType.ANYONE_WITH_LINK.equals(materialAccessType)) {
            log.info("Validate workspace can share material with anyone with link has started. workspaceId: {}", workspaceId);
            WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
            validateWorkspaceHasAnyoneWithLinkMaterialAccess(workspaceDto);
        }
    }

    public void validateProjectsWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(String projectId) {
        log.info("Validate project's workspace has advanced project task visibility access has started. projectId: {}", projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(projectDto.getWorkspaceId());
    }

    public void validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(String workspaceId) {
        log.info("Validate workspace has advanced project task visibility access has started. workspaceId: {}", workspaceId);
        WorkspaceDto workspaceDto = workspaceRetrieveService.retrieveWorkspaceWithId(workspaceId);
        validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(workspaceDto);
    }

    public void validateWorkspaceHasAdvancedProjectTaskVisibilityTypesAccess(WorkspaceDto workspaceDto) {
        if (WorkspaceTier.BASIC.equals(workspaceDto.getTier())) {
            throw new WorkspaceExceedsTierLimitsException();
        }
    }

    private void validateWorkspaceHasAnyoneWithLinkMaterialAccess(WorkspaceDto workspaceDto) {
        if (WorkspaceTier.BASIC.equals(workspaceDto.getTier())) {
            throw new WorkspaceExceedsTierLimitsException("workspace.tier.anyone-with-link-material-not-allowed");
        }
    }

    private long retrieveActiveMemberAndInvitationCount(String workspaceId) {
        Long activeMemberCount = workspaceMemberListingService.workspaceActiveMemberCount(workspaceId);
        Long activeInvitationCount = workspaceInvitationListingService.workspaceActiveMemberInvitationCount(workspaceId);
        log.info("activeMemberCount: {}, activeInvitationCount: {}", activeMemberCount, activeInvitationCount);
        return activeMemberCount + activeInvitationCount;
    }
}
