package co.jinear.core.manager.workspace;

import co.jinear.core.converter.workspace.WorkspaceActivitySearchVoConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityChangedDomainsDto;
import co.jinear.core.model.response.workspace.WorkspaceActivityChangedDomainsResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivitySearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceActivityChangedDomainsManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final WorkspaceActivitySearchService workspaceActivitySearchService;
    private final WorkspaceActivitySearchVoConverter workspaceActivitySearchVoConverter;

    public WorkspaceActivityChangedDomainsResponse retrieveChangedDomains(String workspaceId, String cursor) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.debug("Retrieve changed domains has started. currentAccountId: {}, workspaceId: {}, cursor: {}", currentAccountId, workspaceId, cursor);
        boolean accountWorkspaceAdminOrOwner = workspaceValidator.isWorkspaceAdminOrOwner(currentAccountId, workspaceId);
        List<ProjectMemberDto> projectMembershipsOfAccount = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(currentAccountId, workspaceId);
        WorkspaceActivitySearchVo workspaceActivitySearchVo = workspaceActivitySearchVoConverter.convert(workspaceId, currentAccountId, accountWorkspaceAdminOrOwner, projectMembershipsOfAccount, currentAccountSessionId);
        WorkspaceActivityChangedDomainsDto workspaceActivityChangedDomainsDto = workspaceActivitySearchService.retrieveChangedDomainsAfterCursor(workspaceActivitySearchVo, cursor);
        return mapResponse(workspaceActivityChangedDomainsDto);
    }

    private WorkspaceActivityChangedDomainsResponse mapResponse(WorkspaceActivityChangedDomainsDto workspaceActivityChangedDomainsDto) {
        WorkspaceActivityChangedDomainsResponse workspaceActivityChangedDomainsResponse = new WorkspaceActivityChangedDomainsResponse();
        workspaceActivityChangedDomainsResponse.setWorkspaceActivityChangedDomainsDto(workspaceActivityChangedDomainsDto);
        return workspaceActivityChangedDomainsResponse;
    }
}
