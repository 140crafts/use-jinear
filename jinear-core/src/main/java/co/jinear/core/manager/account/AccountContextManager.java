package co.jinear.core.manager.account;

import co.jinear.core.model.dto.account.AccountContextDto;
import co.jinear.core.model.dto.account.AccountContextProjectDto;
import co.jinear.core.model.dto.account.AccountContextWorkspaceDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import co.jinear.core.system.util.ZonedDateHelper;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountContextManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final AccountRetrieveService accountRetrieveService;
    private final WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    private final WorkspaceMemberListingService workspaceMemberListingService;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;
    private final TopicRetrieveService topicRetrieveService;
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    public AccountContextDto retrieveAccountContext(String workspaceId, boolean includeMembers) {
        String currentAccountId = sessionInfoService.currentAccountId();
        if (Objects.nonNull(workspaceId)) {
            workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        }
        log.info("Retrieve account context has started. accountId: {}, workspaceId: {}, includeMembers: {}", currentAccountId, workspaceId, includeMembers);
        List<DetailedWorkspaceMemberDto> workspaceMemberships = workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(currentAccountId);
        List<ProjectMemberDto> allProjectMemberships = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(currentAccountId);
        List<ProjectMemberDto> projectMemberships = activeProjectMemberships(allProjectMemberships);

        AccountContextDto accountContextDto = new AccountContextDto();
        populateAccount(accountContextDto, currentAccountId);
        populateDefaults(accountContextDto, currentAccountId, workspaceMemberships, projectMemberships);
        populateWorkspaces(accountContextDto, workspaceMemberships, projectMemberships, workspaceId, includeMembers);
        log.info("Retrieve account context has finished. workspaceCount: {}", accountContextDto.getWorkspaces().size());
        return accountContextDto;
    }

    private List<ProjectMemberDto> activeProjectMemberships(List<ProjectMemberDto> projectMemberships) {
        List<ProjectMemberDto> active = new ArrayList<>();
        for (ProjectMemberDto projectMembership : projectMemberships) {
            if (ProjectStateType.ACTIVE.equals(projectMembership.getProject().getProjectState())) {
                active.add(projectMembership);
            }
        }
        return active;
    }

    private void populateAccount(AccountContextDto accountContextDto, String accountId) {
        AccountDto accountDto = accountRetrieveService.retrieve(accountId);
        ZoneId accountZoneId = ZonedDateHelper.zoneIdOrUtc(accountDto.getTimeZone());
        String ianaTimeZone = ZonedDateHelper.ianaZoneIdOf(accountZoneId);
        ZonedDateTime now = ZonedDateTime.now(accountZoneId);
        accountContextDto.setAccountId(accountDto.getAccountId());
        accountContextDto.setUsername(accountDto.getUsername());
        accountContextDto.setLocaleType(accountDto.getLocaleType());
        accountContextDto.setTimeZone(ianaTimeZone);
        accountContextDto.setNow(now);
    }

    private void populateDefaults(AccountContextDto accountContextDto, String accountId,
                                  List<DetailedWorkspaceMemberDto> workspaceMemberships,
                                  List<ProjectMemberDto> projectMemberships) {
        Optional<WorkspaceDisplayPreferenceDto> preference = workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(accountId);
        if (preference.isEmpty()) {
            return;
        }
        String preferredWorkspaceId = preference.get().getPreferredWorkspaceId();
        String preferredProjectId = preference.get().getPreferredProjectId();
        if (isWorkspaceMember(workspaceMemberships, preferredWorkspaceId)) {
            accountContextDto.setPreferredWorkspaceId(preferredWorkspaceId);
        }
        if (isProjectMemberWithinWorkspace(projectMemberships, preferredProjectId, accountContextDto.getPreferredWorkspaceId())) {
            accountContextDto.setPreferredProjectId(preferredProjectId);
        }
    }

    private boolean isWorkspaceMember(List<DetailedWorkspaceMemberDto> workspaceMemberships, String workspaceId) {
        for (DetailedWorkspaceMemberDto workspaceMembership : workspaceMemberships) {
            if (workspaceMembership.getWorkspaceId().equals(workspaceId)) {
                return true;
            }
        }
        return false;
    }

    private boolean isProjectMemberWithinWorkspace(List<ProjectMemberDto> projectMemberships, String projectId, String workspaceId) {
        for (ProjectMemberDto projectMembership : projectMemberships) {
            if (projectMembership.getProjectId().equals(projectId) && projectMembership.getWorkspaceId().equals(workspaceId)) {
                return true;
            }
        }
        return false;
    }

    private void populateWorkspaces(AccountContextDto accountContextDto,
                                    List<DetailedWorkspaceMemberDto> workspaceMemberships,
                                    List<ProjectMemberDto> projectMemberships,
                                    String workspaceId, boolean includeMembers) {
        List<AccountContextWorkspaceDto> workspaces = new ArrayList<>();
        for (DetailedWorkspaceMemberDto membership : workspaceMemberships) {
            if (Objects.nonNull(workspaceId) && !membership.getWorkspaceId().equals(workspaceId)) {
                continue;
            }
            AccountContextWorkspaceDto accountContextWorkspaceDto = new AccountContextWorkspaceDto();
            populateWorkspace(accountContextWorkspaceDto, membership, includeMembers);
            populateProjects(accountContextWorkspaceDto, projectMemberships);
            workspaces.add(accountContextWorkspaceDto);
        }
        accountContextDto.setWorkspaces(workspaces);
    }

    private void populateWorkspace(AccountContextWorkspaceDto accountContextWorkspaceDto, DetailedWorkspaceMemberDto membership, boolean includeMembers) {
        Long memberCount = workspaceMemberListingService.workspaceActiveMemberCount(membership.getWorkspaceId());
        accountContextWorkspaceDto.setMembership(membership);
        accountContextWorkspaceDto.setMemberCount(memberCount);
        if (includeMembers) {
            List<WorkspaceMemberDto> members = workspaceMemberListingService.listAllWorkspaceMembers(membership.getWorkspaceId());
            accountContextWorkspaceDto.setMembers(members);
        }
    }

    private void populateProjects(AccountContextWorkspaceDto accountContextWorkspaceDto, List<ProjectMemberDto> projectMemberships) {
        String workspaceId = accountContextWorkspaceDto.getMembership().getWorkspaceId();
        List<AccountContextProjectDto> projects = new ArrayList<>();
        for (ProjectMemberDto projectMembership : projectMemberships) {
            if (!projectMembership.getWorkspaceId().equals(workspaceId)) {
                continue;
            }
            AccountContextProjectDto accountContextProjectDto = new AccountContextProjectDto();
            populateProject(accountContextProjectDto, projectMembership);
            projects.add(accountContextProjectDto);
        }
        accountContextWorkspaceDto.setProjects(projects);
    }

    private void populateProject(AccountContextProjectDto accountContextProjectDto, ProjectMemberDto projectMembership) {
        ProjectDto project = projectMembership.getProject();
        List<ProjectWorkflowStatusDto> workflowStatuses = workflowStatusesInBoardOrder(project.getWorkflowStatuses());
        List<TopicDto> topics = topicRetrieveService.retrieveAllProjectTopics(project.getProjectId());
        List<TaskCustomFieldDto> workspaceAndProjectCustomFieldsCombined = taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(project.getWorkspaceId(), project.getProjectId());
        accountContextProjectDto.setMembership(projectMembership);
        accountContextProjectDto.setWorkflowStatuses(workflowStatuses);
        accountContextProjectDto.setTopics(topics);
        accountContextProjectDto.setWorkspaceAndProjectCustomFieldsCombined(workspaceAndProjectCustomFieldsCombined);
    }

    private List<ProjectWorkflowStatusDto> workflowStatusesInBoardOrder(Set<ProjectWorkflowStatusDto> workflowStatuses) {
        List<ProjectWorkflowStatusDto> ordered = new ArrayList<>();
        if (Objects.isNull(workflowStatuses)) {
            return ordered;
        }
        for (ProjectWorkflowStateGroup workflowStateGroup : ProjectWorkflowStateGroup.values()) {
            List<ProjectWorkflowStatusDto> groupStatuses = statusesOfGroupByOrder(workflowStatuses, workflowStateGroup);
            ordered.addAll(groupStatuses);
        }
        return ordered;
    }

    private List<ProjectWorkflowStatusDto> statusesOfGroupByOrder(Set<ProjectWorkflowStatusDto> workflowStatuses, ProjectWorkflowStateGroup workflowStateGroup) {
        List<ProjectWorkflowStatusDto> groupStatuses = new ArrayList<>();
        for (ProjectWorkflowStatusDto workflowStatus : workflowStatuses) {
            if (workflowStateGroup.equals(workflowStatus.getWorkflowStateGroup())) {
                insertByOrder(groupStatuses, workflowStatus);
            }
        }
        return groupStatuses;
    }

    private void insertByOrder(List<ProjectWorkflowStatusDto> groupStatuses, ProjectWorkflowStatusDto workflowStatus) {
        int index = 0;
        while (index < groupStatuses.size() && orderOf(groupStatuses.get(index)) <= orderOf(workflowStatus)) {
            index++;
        }
        groupStatuses.add(index, workflowStatus);
    }

    private int orderOf(ProjectWorkflowStatusDto workflowStatus) {
        return Objects.isNull(workflowStatus.getOrder()) ? Integer.MAX_VALUE : workflowStatus.getOrder();
    }
}
