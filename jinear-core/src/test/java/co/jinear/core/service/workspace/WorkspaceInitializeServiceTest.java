package co.jinear.core.service.workspace;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.username.UsernameDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import co.jinear.core.model.enumtype.username.UsernameRelatedObjectType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import co.jinear.core.model.vo.notebook.NotebookInitializeVo;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.model.vo.username.InitializeUsernameVo;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.model.vo.workspace.WorkspaceSettingsInitializeVo;
import co.jinear.core.repository.WorkspaceRepository;
import co.jinear.core.service.note.notebook.NotebookOperationService;
import co.jinear.core.service.project.ProjectInitializeService;
import co.jinear.core.service.slack.SlackService;
import co.jinear.core.service.username.UsernameService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkspaceInitializeServiceTest extends BaseTest {

    private static final String OWNER_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TITLE = "Acme Corp";
    private static final String DESCRIPTION = "Acme workspace";
    private static final String HANDLE = "acme";
    private static final String ASSIGNED_USERNAME = "acme-x1";

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private UsernameService usernameService;
    @Mock
    private WorkspaceSettingService workspaceSettingService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    @Mock
    private ProjectInitializeService projectInitializeService;
    @Mock
    private NotebookOperationService notebookOperationService;
    @Mock
    private SlackService slackService;
    @Mock
    private GenericJinearProperties genericJinearProperties;

    private WorkspaceInitializeService workspaceInitializeService;

    @BeforeEach
    void setUp() {
        workspaceInitializeService = new WorkspaceInitializeService(
                workspaceRepository,
                usernameService,
                workspaceSettingService,
                workspaceMemberService,
                workspaceDisplayPreferenceService,
                projectInitializeService,
                notebookOperationService,
                slackService,
                genericJinearProperties
        );
    }

    @Test
    void should_initialize_basic_workspace_with_owner_initial_project_notebook_and_preferences() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        WorkspaceSettingDto workspaceSettingDto = new WorkspaceSettingDto();
        when(genericJinearProperties.getRemovePricing()).thenReturn(Boolean.FALSE);
        when(workspaceRepository.saveAndFlush(any(Workspace.class))).thenReturn(buildSavedWorkspace(WorkspaceTier.BASIC));
        when(usernameService.assignUsername(any(InitializeUsernameVo.class))).thenReturn(buildUsername());
        when(workspaceSettingService.initializeWorkspaceSettings(any(WorkspaceSettingsInitializeVo.class))).thenReturn(workspaceSettingDto);
        when(projectInitializeService.initializeProject(any(ProjectInitializeVo.class))).thenReturn(buildInitialProject());

        WorkspaceDto workspaceDto = workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        assertThat(workspaceDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceDto.getTitle()).isEqualTo(TITLE);
        assertThat(workspaceDto.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(workspaceDto.getTier()).isEqualTo(WorkspaceTier.BASIC);
        assertThat(workspaceDto.getUsername()).isEqualTo(ASSIGNED_USERNAME);
        assertThat(workspaceDto.getSettings()).isSameAs(workspaceSettingDto);
        ArgumentCaptor<Workspace> workspaceCaptor = ArgumentCaptor.forClass(Workspace.class);
        verify(workspaceRepository).saveAndFlush(workspaceCaptor.capture());
        Workspace newWorkspace = workspaceCaptor.getValue();
        assertThat(newWorkspace.getTitle()).isEqualTo(TITLE);
        assertThat(newWorkspace.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(newWorkspace.getTier()).isEqualTo(WorkspaceTier.BASIC);
    }

    @Test
    void should_initialize_pro_workspace_when_pricing_is_removed() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        when(genericJinearProperties.getRemovePricing()).thenReturn(Boolean.TRUE);
        when(workspaceRepository.saveAndFlush(any(Workspace.class))).thenReturn(buildSavedWorkspace(WorkspaceTier.PRO));
        when(usernameService.assignUsername(any(InitializeUsernameVo.class))).thenReturn(buildUsername());
        when(projectInitializeService.initializeProject(any(ProjectInitializeVo.class))).thenReturn(buildInitialProject());

        WorkspaceDto workspaceDto = workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        assertThat(workspaceDto.getTier()).isEqualTo(WorkspaceTier.PRO);
        ArgumentCaptor<Workspace> workspaceCaptor = ArgumentCaptor.forClass(Workspace.class);
        verify(workspaceRepository).saveAndFlush(workspaceCaptor.capture());
        assertThat(workspaceCaptor.getValue().getTier()).isEqualTo(WorkspaceTier.PRO);
    }

    @Test
    void should_assign_handle_as_workspace_username_with_given_collision_rule() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        stubCollaborators();

        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        ArgumentCaptor<InitializeUsernameVo> usernameCaptor = ArgumentCaptor.forClass(InitializeUsernameVo.class);
        verify(usernameService).assignUsername(usernameCaptor.capture());
        InitializeUsernameVo initializeUsernameVo = usernameCaptor.getValue();
        assertThat(initializeUsernameVo.getRelatedObjectId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeUsernameVo.getRelatedObjectType()).isEqualTo(UsernameRelatedObjectType.WORKSPACE);
        assertThat(initializeUsernameVo.getUsername()).isEqualTo(HANDLE);
        assertThat(initializeUsernameVo.getAppendRandomStrOnCollision()).isFalse();
    }

    @Test
    void should_append_random_string_on_username_collision_when_rule_is_not_given() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(null);
        stubCollaborators();

        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        ArgumentCaptor<InitializeUsernameVo> usernameCaptor = ArgumentCaptor.forClass(InitializeUsernameVo.class);
        verify(usernameService).assignUsername(usernameCaptor.capture());
        assertThat(usernameCaptor.getValue().getAppendRandomStrOnCollision()).isTrue();
    }

    @Test
    void should_initialize_settings_and_owner_membership() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        stubCollaborators();

        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        ArgumentCaptor<WorkspaceSettingsInitializeVo> settingsCaptor = ArgumentCaptor.forClass(WorkspaceSettingsInitializeVo.class);
        ArgumentCaptor<InitializeWorkspaceMemberVo> memberCaptor = ArgumentCaptor.forClass(InitializeWorkspaceMemberVo.class);
        verify(workspaceSettingService).initializeWorkspaceSettings(settingsCaptor.capture());
        verify(workspaceMemberService).initializeWorkspaceMember(memberCaptor.capture());
        WorkspaceSettingsInitializeVo workspaceSettingsInitializeVo = settingsCaptor.getValue();
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = memberCaptor.getValue();
        assertThat(workspaceSettingsInitializeVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceSettingsInitializeVo.getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        assertThat(workspaceSettingsInitializeVo.getJoinType()).isEqualTo(WorkspaceJoinType.NEVER);
        assertThat(initializeWorkspaceMemberVo.getAccountId()).isEqualTo(OWNER_ID);
        assertThat(initializeWorkspaceMemberVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeWorkspaceMemberVo.getRole()).isEqualTo(WorkspaceAccountRoleType.OWNER);
    }

    @Test
    void should_initialize_project_synced_with_workspace_using_first_three_letters_of_title() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        stubCollaborators();

        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        ArgumentCaptor<ProjectInitializeVo> projectCaptor = ArgumentCaptor.forClass(ProjectInitializeVo.class);
        verify(projectInitializeService).initializeProject(projectCaptor.capture());
        ProjectInitializeVo projectInitializeVo = projectCaptor.getValue();
        assertThat(projectInitializeVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(projectInitializeVo.getName()).isEqualTo(TITLE);
        assertThat(projectInitializeVo.getTag()).isEqualTo("acm");
        assertThat(projectInitializeVo.getUsername()).isEqualTo("acm");
        assertThat(projectInitializeVo.getVisibility()).isEqualTo(ProjectVisibilityType.VISIBLE);
        assertThat(projectInitializeVo.getJoinMethod()).isEqualTo(ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);
        assertThat(projectInitializeVo.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        assertThat(projectInitializeVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(projectInitializeVo.getInitializedBy()).isEqualTo(OWNER_ID);
    }

    @Test
    void should_use_whole_title_for_project_tag_when_title_is_shorter_than_three_letters() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        Workspace savedWorkspace = buildSavedWorkspace(WorkspaceTier.BASIC);
        savedWorkspace.setTitle("Ab");
        when(genericJinearProperties.getRemovePricing()).thenReturn(Boolean.FALSE);
        when(workspaceRepository.saveAndFlush(any(Workspace.class))).thenReturn(savedWorkspace);
        when(usernameService.assignUsername(any(InitializeUsernameVo.class))).thenReturn(buildUsername());
        when(projectInitializeService.initializeProject(any(ProjectInitializeVo.class))).thenReturn(buildInitialProject());

        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        ArgumentCaptor<ProjectInitializeVo> projectCaptor = ArgumentCaptor.forClass(ProjectInitializeVo.class);
        verify(projectInitializeService).initializeProject(projectCaptor.capture());
        assertThat(projectCaptor.getValue().getTag()).isEqualTo("ab");
        assertThat(projectCaptor.getValue().getUsername()).isEqualTo("ab");
    }

    @Test
    void should_initialize_public_notebook_named_after_username_and_set_preferences() {
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo(Boolean.FALSE);
        stubCollaborators();

        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);

        ArgumentCaptor<NotebookInitializeVo> notebookCaptor = ArgumentCaptor.forClass(NotebookInitializeVo.class);
        verify(notebookOperationService).initialize(notebookCaptor.capture());
        NotebookInitializeVo notebookInitializeVo = notebookCaptor.getValue();
        assertThat(notebookInitializeVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(notebookInitializeVo.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(notebookInitializeVo.getOwnerSessionId()).isEqualTo("session-1");
        assertThat(notebookInitializeVo.getTitle()).isEqualTo(ASSIGNED_USERNAME);
        assertThat(notebookInitializeVo.getVisibility()).isEqualTo(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
        InOrder inOrder = Mockito.inOrder(workspaceDisplayPreferenceService, slackService);
        inOrder.verify(workspaceDisplayPreferenceService).setAccountPreferredWorkspace(OWNER_ID, WORKSPACE_ID);
        inOrder.verify(workspaceDisplayPreferenceService).setAccountPreferredProjectId(OWNER_ID, PROJECT_ID);
        inOrder.verify(slackService).sendEventMessage("New Workspace with username: " + ASSIGNED_USERNAME);
    }

    private void stubCollaborators() {
        when(genericJinearProperties.getRemovePricing()).thenReturn(Boolean.FALSE);
        when(workspaceRepository.saveAndFlush(any(Workspace.class))).thenReturn(buildSavedWorkspace(WorkspaceTier.BASIC));
        when(usernameService.assignUsername(any(InitializeUsernameVo.class))).thenReturn(buildUsername());
        when(projectInitializeService.initializeProject(any(ProjectInitializeVo.class))).thenReturn(buildInitialProject());
    }

    private WorkspaceInitializeVo buildInitializeVo(Boolean appendRandomStrOnCollision) {
        WorkspaceInitializeVo workspaceInitializeVo = new WorkspaceInitializeVo();
        workspaceInitializeVo.setOwnerId(OWNER_ID);
        workspaceInitializeVo.setOwnerSessionId("session-1");
        workspaceInitializeVo.setTitle(TITLE);
        workspaceInitializeVo.setDescription(DESCRIPTION);
        workspaceInitializeVo.setHandle(HANDLE);
        workspaceInitializeVo.setVisibility(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        workspaceInitializeVo.setJoinType(WorkspaceJoinType.NEVER);
        workspaceInitializeVo.setAppendRandomStrOnCollision(appendRandomStrOnCollision);
        workspaceInitializeVo.setLocale(LocaleType.TR);
        return workspaceInitializeVo;
    }

    private Workspace buildSavedWorkspace(WorkspaceTier workspaceTier) {
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setTitle(TITLE);
        workspace.setDescription(DESCRIPTION);
        workspace.setTier(workspaceTier);
        return workspace;
    }

    private UsernameDto buildUsername() {
        UsernameDto usernameDto = new UsernameDto();
        usernameDto.setUsername(ASSIGNED_USERNAME);
        return usernameDto;
    }

    private ProjectDto buildInitialProject() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        return projectDto;
    }
}
