package co.jinear.core.manager.workspace;

import co.jinear.core.converter.workspace.WorkspaceActivityFilterRequestConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.response.workspace.WorkspaceActivityListResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.workspace.activity.WorkspaceActivityFilterService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceActivityFilterManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final WorkspaceActivityFilterRequestConverter workspaceActivityFilterRequestConverter;
    private final WorkspaceActivityFilterService workspaceActivityFilterService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    public WorkspaceActivityListResponse filterActivities(WorkspaceActivityFilterRequest workspaceActivityFilterRequest) {
        String currentAccount = sessionInfoService.currentAccountId();
        validateWorkspaceAccess(currentAccount, workspaceActivityFilterRequest.getWorkspaceId());

        validateProjectIdListHasNoBlankElement(workspaceActivityFilterRequest);
        List<ProjectMemberDto> memberships = retrieveMemberships(workspaceActivityFilterRequest, currentAccount);
        validateAccountMembershipsInRequestedProjects(workspaceActivityFilterRequest, memberships);
        validateProjectTaskVisibilityAndMemberRoleForAll(memberships);
        WorkspaceActivityFilterVo workspaceActivityFilterVo = workspaceActivityFilterRequestConverter.convert(workspaceActivityFilterRequest, memberships);
        Page<WorkspaceActivityDto> workspaceActivityDtoPage = workspaceActivityFilterService.filterActivities(workspaceActivityFilterVo);
        Page<WorkspaceActivityDto> workspaceActivityDtoPageWithHiddenRelationsMasked = maskRelationsHiddenFromAccountInActivities(currentAccount, memberships, workspaceActivityDtoPage);
        return mapResponse(workspaceActivityDtoPageWithHiddenRelationsMasked);
    }

    private Page<WorkspaceActivityDto> maskRelationsHiddenFromAccountInActivities(String accountId, List<ProjectMemberDto> projectMembershipsOfAccount, Page<WorkspaceActivityDto> workspaceActivityDtoPage) {
        List<WorkspaceActivityDto> activitiesWithHiddenRelationsMasked = taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachActivity(accountId, projectMembershipsOfAccount, workspaceActivityDtoPage.getContent());
        return new PageImpl<>(activitiesWithHiddenRelationsMasked, workspaceActivityDtoPage.getPageable(), workspaceActivityDtoPage.getTotalElements());
    }

    private List<ProjectMemberDto> retrieveMemberships(WorkspaceActivityFilterRequest workspaceActivityFilterRequest, String currentAccount) {
        String workspaceId = workspaceActivityFilterRequest.getWorkspaceId();
        return Optional.of(workspaceActivityFilterRequest)
                .map(WorkspaceActivityFilterRequest::getProjectIdList)
                .filter(projectIds -> !projectIds.isEmpty())
                .map(projectIds -> projectMemberRetrieveService.retrieveMemberships(workspaceId, currentAccount, projectIds))
                .orElseGet(() -> projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(currentAccount, workspaceId));

    }

    private void validateWorkspaceAccess(String accountId, String workspaceId) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
    }

    private void validateProjectTaskVisibilityAndMemberRoleForAll(List<ProjectMemberDto> memberships) {
        memberships.forEach(this::validateProjectTaskVisibilityAndMemberRole);
    }

    private void validateAccountMembershipsInRequestedProjects(WorkspaceActivityFilterRequest workspaceActivityFilterRequest, List<ProjectMemberDto> memberships) {
        List<String> projectIdList = workspaceActivityFilterRequest.getProjectIdList();
        if (Objects.nonNull(projectIdList) && memberships.size() != projectIdList.size()) {
            throw new NoAccessException();
        }
    }

    private void validateProjectTaskVisibilityAndMemberRole(ProjectMemberDto projectMemberDto) {
        ProjectDto projectDto = projectMemberDto.getProject();
        ProjectMemberRoleType role = projectMemberDto.getRole();

        if (OWNER_ASSIGNEE_AND_ADMINS.equals(projectDto.getTaskVisibility()) && !List.of(ProjectMemberRoleType.ADMIN, ProjectMemberRoleType.MEMBER).contains(role)) {
            throw new NoAccessException();
        }
    }

    private void validateProjectIdListHasNoBlankElement(WorkspaceActivityFilterRequest workspaceActivityFilterRequest) {
        Optional.of(workspaceActivityFilterRequest)
                .map(WorkspaceActivityFilterRequest::getProjectIdList)
                .map(Collection::stream)
                .filter(projectIdStream -> projectIdStream.anyMatch(StringUtils::isBlank))
                .ifPresent(projectIdStream -> {
                    throw new NotValidException();
                });
    }

    private WorkspaceActivityListResponse mapResponse(Page<WorkspaceActivityDto> workspaceActivityDtoPage) {
        WorkspaceActivityListResponse workspaceActivityListResponse = new WorkspaceActivityListResponse();
        workspaceActivityListResponse.setWorkspaceActivityDtoPageDto(new PageDto<>(workspaceActivityDtoPage));
        return workspaceActivityListResponse;
    }
}
