package co.jinear.core.service.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamConverter;
import co.jinear.core.converter.team.TeamDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.team.TeamJoinMethodType;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.vo.team.TeamInitializeVo;
import co.jinear.core.model.vo.team.member.TeamMemberAddVo;
import co.jinear.core.model.vo.team.workflow.InitializeTeamWorkflowStatusVo;
import co.jinear.core.repository.TeamRepository;
import co.jinear.core.service.mail.LocaleStringService;
import co.jinear.core.service.slack.SlackService;
import co.jinear.core.service.team.member.TeamMemberService;
import co.jinear.core.service.team.member.TeamMemberSyncService;
import co.jinear.core.service.team.workflow.TeamWorkflowStatusService;
import co.jinear.core.validator.team.TeamValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TeamInitializeServiceTest extends BaseTest {

    private static final String TEAM_ID = "team-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String TEAM_NAME = "Core Team";

    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamValidator teamValidator;
    @Mock
    private TeamWorkflowStatusService teamWorkflowStatusService;
    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private TeamMemberSyncService teamMemberSyncService;
    @Mock
    private TeamConverter teamConverter;
    @Mock
    private TeamDtoConverter teamDtoConverter;
    @Mock
    private TeamMemberService teamMemberService;
    @Mock
    private SlackService slackService;

    private TeamInitializeService teamInitializeService;

    @BeforeEach
    void setUp() {
        teamInitializeService = new TeamInitializeService(
                teamRepository,
                teamValidator,
                teamWorkflowStatusService,
                localeStringService,
                teamMemberSyncService,
                teamConverter,
                teamDtoConverter,
                teamMemberService,
                slackService
        );
    }

    @Test
    void should_sanitize_tag_and_username_before_validation_and_mapping() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("Qa Team", "Çore Team!");
        stubSaveAndWorkflow(teamInitializeVo, TeamJoinMethodType.ON_DEMAND);

        teamInitializeService.initializeTeam(teamInitializeVo);

        assertThat(teamInitializeVo.getTag()).isEqualTo("qa-team");
        assertThat(teamInitializeVo.getUsername()).isEqualTo("core-team");
        verify(teamValidator).validateTeamNameIsNotUsedInWorkspace(TEAM_NAME, WORKSPACE_ID);
        verify(teamValidator).validateTeamTagIsNotUsedInWorkspace("qa-team", WORKSPACE_ID);
        verify(teamValidator).validateTeamUsernameIsNotUsedInWorkspace("core-team", WORKSPACE_ID);
    }

    @Test
    void should_add_initializer_as_admin_and_skip_sync_for_on_demand_team() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(teamInitializeVo, TeamJoinMethodType.ON_DEMAND);

        teamInitializeService.initializeTeam(teamInitializeVo);

        ArgumentCaptor<TeamMemberAddVo> teamMemberCaptor = ArgumentCaptor.forClass(TeamMemberAddVo.class);
        verify(teamMemberService).addTeamMember(teamMemberCaptor.capture());
        TeamMemberAddVo teamMemberAddVo = teamMemberCaptor.getValue();
        assertThat(teamMemberAddVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(teamMemberAddVo.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(teamMemberAddVo.getRole()).isEqualTo(TeamMemberRoleType.ADMIN);
        verify(teamMemberSyncService, never()).syncTeamMembersWithWorkspace(anyString(), anyString());
    }

    @Test
    void should_sync_members_with_workspace_for_sync_team() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(teamInitializeVo, TeamJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);

        teamInitializeService.initializeTeam(teamInitializeVo);

        verify(teamMemberSyncService).syncTeamMembersWithWorkspace(TEAM_ID, ACCOUNT_ID);
    }

    @Test
    void should_create_five_default_statuses_with_localized_names_in_order() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(teamInitializeVo, TeamJoinMethodType.ON_DEMAND);

        teamInitializeService.initializeTeam(teamInitializeVo);

        ArgumentCaptor<InitializeTeamWorkflowStatusVo> statusCaptor = ArgumentCaptor.forClass(InitializeTeamWorkflowStatusVo.class);
        verify(teamWorkflowStatusService, times(5)).initializeTeamWorkflowStatus(statusCaptor.capture());
        List<InitializeTeamWorkflowStatusVo> statuses = statusCaptor.getAllValues();
        assertThat(statuses).extracting(InitializeTeamWorkflowStatusVo::getWorkflowStateGroup).containsExactly(
                TeamWorkflowStateGroup.BACKLOG,
                TeamWorkflowStateGroup.NOT_STARTED,
                TeamWorkflowStateGroup.STARTED,
                TeamWorkflowStateGroup.COMPLETED,
                TeamWorkflowStateGroup.CANCELLED);
        assertThat(statuses).extracting(InitializeTeamWorkflowStatusVo::getName).containsExactly(
                "Birikmis", "Baslanmadi", "Baslandi", "Tamamlandi", "Iptal");
        assertThat(statuses).extracting(InitializeTeamWorkflowStatusVo::getTeamId).containsOnly(TEAM_ID);
        assertThat(statuses).extracting(InitializeTeamWorkflowStatusVo::getWorkspaceId).containsOnly(WORKSPACE_ID);
    }

    @Test
    void should_send_slack_message_and_return_saved_team() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("QA", "core");
        TeamDto teamDto = stubSaveAndWorkflow(teamInitializeVo, TeamJoinMethodType.ON_DEMAND);

        TeamDto result = teamInitializeService.initializeTeam(teamInitializeVo);

        assertThat(result).isSameAs(teamDto);
        verify(slackService).sendEventMessage("New Team with username: core");
    }

    @Test
    void should_throw_exception_when_tag_is_missing() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo(null, "core");

        assertThatThrownBy(() -> teamInitializeService.initializeTeam(teamInitializeVo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(teamValidator, teamConverter, teamRepository, teamMemberService, teamWorkflowStatusService, slackService);
    }

    @Test
    void should_throw_exception_when_username_is_missing() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("QA", null);

        assertThatThrownBy(() -> teamInitializeService.initializeTeam(teamInitializeVo))
                .isInstanceOf(BusinessException.class);

        verify(teamValidator, never()).validateTeamUsernameIsNotUsedInWorkspace(anyString(), anyString());
        verifyNoInteractions(teamConverter, teamRepository, teamMemberService, teamWorkflowStatusService, slackService);
    }

    @Test
    void should_not_save_when_team_name_is_taken() {
        TeamInitializeVo teamInitializeVo = buildInitializeVo("QA", "core");
        doThrow(new BusinessException("workspace.team.team-name-is-taken"))
                .when(teamValidator).validateTeamNameIsNotUsedInWorkspace(TEAM_NAME, WORKSPACE_ID);

        assertThatThrownBy(() -> teamInitializeService.initializeTeam(teamInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.team-name-is-taken");

        verifyNoInteractions(teamConverter, teamRepository, teamMemberService);
    }

    private TeamInitializeVo buildInitializeVo(String tag, String username) {
        TeamInitializeVo teamInitializeVo = new TeamInitializeVo();
        teamInitializeVo.setInitializedBy(ACCOUNT_ID);
        teamInitializeVo.setWorkspaceId(WORKSPACE_ID);
        teamInitializeVo.setName(TEAM_NAME);
        teamInitializeVo.setTag(tag);
        teamInitializeVo.setUsername(username);
        teamInitializeVo.setLocale(LocaleType.TR);
        return teamInitializeVo;
    }

    private TeamDto stubSaveAndWorkflow(TeamInitializeVo teamInitializeVo, TeamJoinMethodType joinMethod) {
        Team team = new Team();
        team.setUsername(teamInitializeVo.getUsername());
        Team savedTeam = new Team();
        savedTeam.setTeamId(TEAM_ID);
        savedTeam.setWorkspaceId(WORKSPACE_ID);
        savedTeam.setInitializedBy(ACCOUNT_ID);
        savedTeam.setJoinMethod(joinMethod);
        TeamDto teamDto = new TeamDto();
        when(teamConverter.map(teamInitializeVo)).thenReturn(team);
        when(teamRepository.saveAndFlush(team)).thenReturn(savedTeam);
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_BACKLOG, LocaleType.TR)).thenReturn("Birikmis");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_NOT_STARTED, LocaleType.TR)).thenReturn("Baslanmadi");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_STARTED, LocaleType.TR)).thenReturn("Baslandi");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_COMPLETED, LocaleType.TR)).thenReturn("Tamamlandi");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_CANCELLED, LocaleType.TR)).thenReturn("Iptal");
        when(teamDtoConverter.map(savedTeam)).thenReturn(teamDto);
        return teamDto;
    }
}
