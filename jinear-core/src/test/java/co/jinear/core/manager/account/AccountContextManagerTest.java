package co.jinear.core.manager.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountContextDto;
import co.jinear.core.model.dto.account.AccountContextTeamDto;
import co.jinear.core.model.dto.account.AccountContextWorkspaceDto;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountContextManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String USERNAME = "user-1";
    private static final String FIRST_WORKSPACE_ID = "workspace-1";
    private static final String SECOND_WORKSPACE_ID = "workspace-2";
    private static final String FIRST_TEAM_ID = "team-1";
    private static final String SECOND_TEAM_ID = "team-2";
    private static final String ARCHIVED_TEAM_ID = "team-archived";
    private static final String ISTANBUL_TIME_ZONE = "Europe/Istanbul";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;

    private AccountContextManager accountContextManager;

    @BeforeEach
    void setUp() {
        accountContextManager = new AccountContextManager(
                sessionInfoService,
                workspaceValidator,
                accountRetrieveService,
                workspaceDisplayPreferenceService,
                workspaceMemberListingService,
                projectMemberRetrieveService,
                topicRetrieveService,
                taskCustomFieldRetrieveService
        );
    }

    @Test
    void should_retrieve_account_context_of_all_workspaces_with_active_teams_only() {
        DetailedWorkspaceMemberDto firstWorkspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        DetailedWorkspaceMemberDto secondWorkspaceMembership = buildWorkspaceMembership(SECOND_WORKSPACE_ID);
        TeamMemberDto firstTeamMembership = buildTeamMembership(FIRST_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ACTIVE, Set.of());
        TeamMemberDto secondTeamMembership = buildTeamMembership(SECOND_TEAM_ID, SECOND_WORKSPACE_ID, ProjectStateType.ACTIVE, Set.of());
        TeamMemberDto archivedTeamMembership = buildTeamMembership(ARCHIVED_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ARCHIVED, Set.of());
        TopicDto topicDto = new TopicDto();
        TaskCustomFieldDto taskCustomFieldDto = new TaskCustomFieldDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(List.of(firstWorkspaceMembership, secondWorkspaceMembership));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(List.of(firstTeamMembership, archivedTeamMembership, secondTeamMembership));
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(ISTANBUL_TIME_ZONE));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(workspaceMemberListingService.workspaceActiveMemberCount(FIRST_WORKSPACE_ID)).thenReturn(3L);
        when(workspaceMemberListingService.workspaceActiveMemberCount(SECOND_WORKSPACE_ID)).thenReturn(1L);
        when(topicRetrieveService.retrieveAllProjectTopics(FIRST_TEAM_ID)).thenReturn(List.of(topicDto));
        when(topicRetrieveService.retrieveAllProjectTopics(SECOND_TEAM_ID)).thenReturn(List.of());
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(FIRST_WORKSPACE_ID, FIRST_TEAM_ID)).thenReturn(List.of(taskCustomFieldDto));
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(SECOND_WORKSPACE_ID, SECOND_TEAM_ID)).thenReturn(List.of());

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        assertThat(accountContextDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountContextDto.getUsername()).isEqualTo(USERNAME);
        assertThat(accountContextDto.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(accountContextDto.getTimeZone()).isEqualTo(ISTANBUL_TIME_ZONE);
        assertThat(accountContextDto.getNow().getZone()).isEqualTo(ZoneId.of(ISTANBUL_TIME_ZONE));
        assertThat(accountContextDto.getPreferredWorkspaceId()).isNull();
        assertThat(accountContextDto.getPreferredTeamId()).isNull();
        List<AccountContextWorkspaceDto> workspaces = accountContextDto.getWorkspaces();
        assertThat(workspaces).extracting(AccountContextWorkspaceDto::getMembership).containsExactly(firstWorkspaceMembership, secondWorkspaceMembership);
        assertThat(workspaces).extracting(AccountContextWorkspaceDto::getMemberCount).containsExactly(3L, 1L);
        assertThat(workspaces).extracting(AccountContextWorkspaceDto::getMembers).containsOnlyNulls();
        AccountContextTeamDto firstTeam = workspaces.get(0).getTeams().get(0);
        assertThat(workspaces.get(0).getTeams()).extracting(AccountContextTeamDto::getMembership).containsExactly(firstTeamMembership);
        assertThat(workspaces.get(1).getTeams()).extracting(AccountContextTeamDto::getMembership).containsExactly(secondTeamMembership);
        assertThat(firstTeam.getTopics()).containsExactly(topicDto);
        assertThat(firstTeam.getWorkspaceAndTeamCustomFieldsCombined()).containsExactly(taskCustomFieldDto);
        verifyNoInteractions(workspaceValidator);
        verify(workspaceMemberListingService, never()).listAllWorkspaceMembers(anyString());
        verify(topicRetrieveService, never()).retrieveAllProjectTopics(ARCHIVED_TEAM_ID);
    }

    @Test
    void should_retrieve_only_requested_workspace_with_members_after_access_is_validated() {
        DetailedWorkspaceMemberDto firstWorkspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        DetailedWorkspaceMemberDto secondWorkspaceMembership = buildWorkspaceMembership(SECOND_WORKSPACE_ID);
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(List.of(firstWorkspaceMembership, secondWorkspaceMembership));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(List.of());
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(ISTANBUL_TIME_ZONE));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(workspaceMemberListingService.workspaceActiveMemberCount(SECOND_WORKSPACE_ID)).thenReturn(2L);
        when(workspaceMemberListingService.listAllWorkspaceMembers(SECOND_WORKSPACE_ID)).thenReturn(List.of(workspaceMemberDto));

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(SECOND_WORKSPACE_ID, true);

        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, SECOND_WORKSPACE_ID);
        assertThat(accountContextDto.getWorkspaces()).hasSize(1);
        AccountContextWorkspaceDto workspace = accountContextDto.getWorkspaces().get(0);
        assertThat(workspace.getMembership()).isSameAs(secondWorkspaceMembership);
        assertThat(workspace.getMembers()).containsExactly(workspaceMemberDto);
        assertThat(workspace.getTeams()).isEmpty();
        verify(workspaceMemberListingService, never()).workspaceActiveMemberCount(FIRST_WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_has_no_access_to_requested_workspace() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, FIRST_WORKSPACE_ID);

        assertThatThrownBy(() -> accountContextManager.retrieveAccountContext(FIRST_WORKSPACE_ID, false))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(workspaceMemberListingService, projectMemberRetrieveService, accountRetrieveService, topicRetrieveService, taskCustomFieldRetrieveService);
    }

    @Test
    void should_order_workflow_statuses_by_group_then_order_with_missing_order_last() {
        TeamWorkflowStatusDto startedSecond = buildWorkflowStatus("started-second", ProjectWorkflowStateGroup.STARTED, 2);
        TeamWorkflowStatusDto backlogWithoutOrder = buildWorkflowStatus("backlog-without-order", ProjectWorkflowStateGroup.BACKLOG, null);
        TeamWorkflowStatusDto cancelled = buildWorkflowStatus("cancelled", ProjectWorkflowStateGroup.CANCELLED, 0);
        TeamWorkflowStatusDto startedFirst = buildWorkflowStatus("started-first", ProjectWorkflowStateGroup.STARTED, 1);
        TeamWorkflowStatusDto backlogFirst = buildWorkflowStatus("backlog-first", ProjectWorkflowStateGroup.BACKLOG, 0);
        Set<TeamWorkflowStatusDto> workflowStatuses = new LinkedHashSet<>(List.of(startedSecond, backlogWithoutOrder, cancelled, startedFirst, backlogFirst));
        DetailedWorkspaceMemberDto workspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        TeamMemberDto teamMembership = buildTeamMembership(FIRST_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ACTIVE, workflowStatuses);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(List.of(workspaceMembership));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(List.of(teamMembership));
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(ISTANBUL_TIME_ZONE));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(workspaceMemberListingService.workspaceActiveMemberCount(FIRST_WORKSPACE_ID)).thenReturn(1L);
        when(topicRetrieveService.retrieveAllProjectTopics(FIRST_TEAM_ID)).thenReturn(List.of());
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(FIRST_WORKSPACE_ID, FIRST_TEAM_ID)).thenReturn(List.of());

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        List<TeamWorkflowStatusDto> orderedStatuses = accountContextDto.getWorkspaces().get(0).getTeams().get(0).getWorkflowStatuses();
        assertThat(orderedStatuses).containsExactly(backlogFirst, backlogWithoutOrder, startedFirst, startedSecond, cancelled);
    }

    @Test
    void should_return_empty_workflow_statuses_when_team_has_none() {
        DetailedWorkspaceMemberDto workspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        TeamMemberDto teamMembership = buildTeamMembership(FIRST_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ACTIVE, null);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(List.of(workspaceMembership));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(List.of(teamMembership));
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(ISTANBUL_TIME_ZONE));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(workspaceMemberListingService.workspaceActiveMemberCount(FIRST_WORKSPACE_ID)).thenReturn(1L);
        when(topicRetrieveService.retrieveAllProjectTopics(FIRST_TEAM_ID)).thenReturn(List.of());
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(FIRST_WORKSPACE_ID, FIRST_TEAM_ID)).thenReturn(List.of());

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        assertThat(accountContextDto.getWorkspaces().get(0).getTeams().get(0).getWorkflowStatuses()).isEmpty();
    }

    @Test
    void should_set_preferred_workspace_and_team_when_account_is_member_of_both() {
        DetailedWorkspaceMemberDto workspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        TeamMemberDto teamMembership = buildTeamMembership(FIRST_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ACTIVE, Set.of());
        WorkspaceDisplayPreferenceDto preference = buildPreference(FIRST_WORKSPACE_ID, FIRST_TEAM_ID);
        stubSingleWorkspaceAndTeam(workspaceMembership, teamMembership, preference);

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        assertThat(accountContextDto.getPreferredWorkspaceId()).isEqualTo(FIRST_WORKSPACE_ID);
        assertThat(accountContextDto.getPreferredTeamId()).isEqualTo(FIRST_TEAM_ID);
    }

    @Test
    void should_not_set_preferred_workspace_and_team_when_account_left_the_workspace() {
        DetailedWorkspaceMemberDto workspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        TeamMemberDto teamMembership = buildTeamMembership(FIRST_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ACTIVE, Set.of());
        WorkspaceDisplayPreferenceDto preference = buildPreference(SECOND_WORKSPACE_ID, FIRST_TEAM_ID);
        stubSingleWorkspaceAndTeam(workspaceMembership, teamMembership, preference);

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        assertThat(accountContextDto.getPreferredWorkspaceId()).isNull();
        assertThat(accountContextDto.getPreferredTeamId()).isNull();
    }

    @Test
    void should_set_only_preferred_workspace_when_account_is_not_member_of_preferred_team() {
        DetailedWorkspaceMemberDto workspaceMembership = buildWorkspaceMembership(FIRST_WORKSPACE_ID);
        TeamMemberDto teamMembership = buildTeamMembership(FIRST_TEAM_ID, FIRST_WORKSPACE_ID, ProjectStateType.ACTIVE, Set.of());
        WorkspaceDisplayPreferenceDto preference = buildPreference(FIRST_WORKSPACE_ID, SECOND_TEAM_ID);
        stubSingleWorkspaceAndTeam(workspaceMembership, teamMembership, preference);

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        assertThat(accountContextDto.getPreferredWorkspaceId()).isEqualTo(FIRST_WORKSPACE_ID);
        assertThat(accountContextDto.getPreferredTeamId()).isNull();
    }

    @Test
    void should_use_utc_when_account_has_no_time_zone() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(List.of());
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(List.of());
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(null));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.empty());

        AccountContextDto accountContextDto = accountContextManager.retrieveAccountContext(null, false);

        assertThat(accountContextDto.getTimeZone()).isEqualTo("UTC");
        assertThat(accountContextDto.getNow().getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(accountContextDto.getWorkspaces()).isEmpty();
    }

    private void stubSingleWorkspaceAndTeam(DetailedWorkspaceMemberDto workspaceMembership, TeamMemberDto teamMembership, WorkspaceDisplayPreferenceDto preference) {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID)).thenReturn(List.of(workspaceMembership));
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID)).thenReturn(List.of(teamMembership));
        when(accountRetrieveService.retrieve(ACCOUNT_ID)).thenReturn(buildAccountDto(ISTANBUL_TIME_ZONE));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.of(preference));
        when(workspaceMemberListingService.workspaceActiveMemberCount(FIRST_WORKSPACE_ID)).thenReturn(1L);
        when(topicRetrieveService.retrieveAllProjectTopics(FIRST_TEAM_ID)).thenReturn(List.of());
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(FIRST_WORKSPACE_ID, FIRST_TEAM_ID)).thenReturn(List.of());
    }

    private AccountDto buildAccountDto(String timeZone) {
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        accountDto.setUsername(USERNAME);
        accountDto.setLocaleType(LocaleType.TR);
        accountDto.setTimeZone(timeZone);
        return accountDto;
    }

    private DetailedWorkspaceMemberDto buildWorkspaceMembership(String workspaceId) {
        DetailedWorkspaceMemberDto detailedWorkspaceMemberDto = new DetailedWorkspaceMemberDto();
        detailedWorkspaceMemberDto.setWorkspaceId(workspaceId);
        detailedWorkspaceMemberDto.setAccountId(ACCOUNT_ID);
        return detailedWorkspaceMemberDto;
    }

    private TeamMemberDto buildTeamMembership(String teamId, String workspaceId, ProjectStateType teamState, Set<TeamWorkflowStatusDto> workflowStatuses) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(teamId);
        teamDto.setWorkspaceId(workspaceId);
        teamDto.setTeamState(teamState);
        teamDto.setWorkflowStatuses(workflowStatuses);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamId(teamId);
        teamMemberDto.setWorkspaceId(workspaceId);
        teamMemberDto.setAccountId(ACCOUNT_ID);
        teamMemberDto.setTeam(teamDto);
        return teamMemberDto;
    }

    private TeamWorkflowStatusDto buildWorkflowStatus(String statusId, ProjectWorkflowStateGroup workflowStateGroup, Integer order) {
        TeamWorkflowStatusDto teamWorkflowStatusDto = new TeamWorkflowStatusDto();
        teamWorkflowStatusDto.setTeamWorkflowStatusId(statusId);
        teamWorkflowStatusDto.setWorkflowStateGroup(workflowStateGroup);
        teamWorkflowStatusDto.setOrder(order);
        return teamWorkflowStatusDto;
    }

    private WorkspaceDisplayPreferenceDto buildPreference(String preferredWorkspaceId, String preferredTeamId) {
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        workspaceDisplayPreferenceDto.setAccountId(ACCOUNT_ID);
        workspaceDisplayPreferenceDto.setPreferredWorkspaceId(preferredWorkspaceId);
        workspaceDisplayPreferenceDto.setPreferredTeamId(preferredTeamId);
        return workspaceDisplayPreferenceDto;
    }
}
