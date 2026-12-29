package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectConverter;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.mail.LocaleStringService;
import co.jinear.core.service.project.member.ProjectMemberService;
import co.jinear.core.service.project.member.ProjectMemberSyncService;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusService;
import co.jinear.core.service.slack.SlackService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterOperationService;
import co.jinear.core.validator.project.ProjectValidator;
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

class ProjectInitializeServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PROJECT_NAME = "Core Project";

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectValidator projectValidator;
    @Mock
    private ProjectWorkflowStatusService projectWorkflowStatusService;
    @Mock
    private LocaleStringService localeStringService;
    @Mock
    private ProjectMemberSyncService projectMemberSyncService;
    @Mock
    private ProjectConverter projectConverter;
    @Mock
    private ProjectDtoConverter projectDtoConverter;
    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private SlackService slackService;
    @Mock
    private TaskQuickFilterOperationService taskQuickFilterOperationService;

    private ProjectInitializeService projectInitializeService;

    @BeforeEach
    void setUp() {
        projectInitializeService = new ProjectInitializeService(
                projectRepository,
                projectValidator,
                projectWorkflowStatusService,
                localeStringService,
                projectMemberSyncService,
                projectConverter,
                projectDtoConverter,
                projectMemberService,
                slackService,
                taskQuickFilterOperationService
        );
    }

    @Test
    void should_sanitize_tag_and_username_before_validation_and_mapping() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("Qa Project", "Çore Project!");
        stubSaveAndWorkflow(projectInitializeVo, ProjectJoinMethodType.ON_DEMAND);

        projectInitializeService.initializeProject(projectInitializeVo);

        assertThat(projectInitializeVo.getTag()).isEqualTo("qa-project");
        assertThat(projectInitializeVo.getUsername()).isEqualTo("core-project");
        verify(projectValidator).validateProjectNameIsNotUsedInWorkspace(PROJECT_NAME, WORKSPACE_ID);
        verify(projectValidator).validateProjectTagIsNotUsedInWorkspace("qa-project", WORKSPACE_ID);
        verify(projectValidator).validateProjectUsernameIsNotUsedInWorkspace("core-project", WORKSPACE_ID);
    }

    @Test
    void should_add_initializer_as_admin_and_skip_sync_for_on_demand_project() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(projectInitializeVo, ProjectJoinMethodType.ON_DEMAND);

        projectInitializeService.initializeProject(projectInitializeVo);

        ArgumentCaptor<ProjectMemberAddVo> projectMemberCaptor = ArgumentCaptor.forClass(ProjectMemberAddVo.class);
        verify(projectMemberService).addProjectMember(projectMemberCaptor.capture());
        ProjectMemberAddVo projectMemberAddVo = projectMemberCaptor.getValue();
        assertThat(projectMemberAddVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(projectMemberAddVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(projectMemberAddVo.getRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
        verify(projectMemberSyncService, never()).syncProjectMembersWithWorkspace(anyString(), anyString());
    }

    @Test
    void should_sync_members_with_workspace_for_sync_project() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(projectInitializeVo, ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);

        projectInitializeService.initializeProject(projectInitializeVo);

        verify(projectMemberSyncService).syncProjectMembersWithWorkspace(PROJECT_ID, ACCOUNT_ID);
    }

    @Test
    void should_create_default_quick_filters() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(projectInitializeVo, ProjectJoinMethodType.ON_DEMAND);

        projectInitializeService.initializeProject(projectInitializeVo);

        verify(taskQuickFilterOperationService).initializeDefaultQuickFiltersOfNewProject(WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_create_five_default_statuses_with_localized_names_in_order() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", "core");
        stubSaveAndWorkflow(projectInitializeVo, ProjectJoinMethodType.ON_DEMAND);

        projectInitializeService.initializeProject(projectInitializeVo);

        ArgumentCaptor<InitializeProjectWorkflowStatusVo> statusCaptor = ArgumentCaptor.forClass(InitializeProjectWorkflowStatusVo.class);
        verify(projectWorkflowStatusService, times(5)).initializeProjectWorkflowStatus(statusCaptor.capture());
        List<InitializeProjectWorkflowStatusVo> statuses = statusCaptor.getAllValues();
        assertThat(statuses).extracting(InitializeProjectWorkflowStatusVo::getWorkflowStateGroup).containsExactly(
                ProjectWorkflowStateGroup.BACKLOG,
                ProjectWorkflowStateGroup.NOT_STARTED,
                ProjectWorkflowStateGroup.STARTED,
                ProjectWorkflowStateGroup.COMPLETED,
                ProjectWorkflowStateGroup.CANCELLED);
        assertThat(statuses).extracting(InitializeProjectWorkflowStatusVo::getName).containsExactly(
                "Birikmis", "Baslanmadi", "Baslandi", "Tamamlandi", "Iptal");
        assertThat(statuses).extracting(InitializeProjectWorkflowStatusVo::getProjectId).containsOnly(PROJECT_ID);
        assertThat(statuses).extracting(InitializeProjectWorkflowStatusVo::getWorkspaceId).containsOnly(WORKSPACE_ID);
    }

    @Test
    void should_send_slack_message_and_return_saved_project() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", "core");
        ProjectDto projectDto = stubSaveAndWorkflow(projectInitializeVo, ProjectJoinMethodType.ON_DEMAND);

        ProjectDto result = projectInitializeService.initializeProject(projectInitializeVo);

        assertThat(result).isSameAs(projectDto);
        verify(slackService).sendEventMessage("New Project with username: core");
    }

    @Test
    void should_throw_exception_when_tag_is_missing() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo(null, "core");

        assertThatThrownBy(() -> projectInitializeService.initializeProject(projectInitializeVo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectValidator, projectConverter, projectRepository, projectMemberService, projectWorkflowStatusService, slackService);
    }

    @Test
    void should_throw_exception_when_username_is_missing() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", null);

        assertThatThrownBy(() -> projectInitializeService.initializeProject(projectInitializeVo))
                .isInstanceOf(BusinessException.class);

        verify(projectValidator, never()).validateProjectUsernameIsNotUsedInWorkspace(anyString(), anyString());
        verifyNoInteractions(projectConverter, projectRepository, projectMemberService, projectWorkflowStatusService, slackService);
    }

    @Test
    void should_not_save_when_project_name_is_taken() {
        ProjectInitializeVo projectInitializeVo = buildInitializeVo("QA", "core");
        doThrow(new BusinessException("workspace.project.project-name-is-taken"))
                .when(projectValidator).validateProjectNameIsNotUsedInWorkspace(PROJECT_NAME, WORKSPACE_ID);

        assertThatThrownBy(() -> projectInitializeService.initializeProject(projectInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.project-name-is-taken");

        verifyNoInteractions(projectConverter, projectRepository, projectMemberService);
    }

    private ProjectInitializeVo buildInitializeVo(String tag, String username) {
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        projectInitializeVo.setInitializedBy(ACCOUNT_ID);
        projectInitializeVo.setWorkspaceId(WORKSPACE_ID);
        projectInitializeVo.setName(PROJECT_NAME);
        projectInitializeVo.setTag(tag);
        projectInitializeVo.setUsername(username);
        projectInitializeVo.setLocale(LocaleType.TR);
        return projectInitializeVo;
    }

    private ProjectDto stubSaveAndWorkflow(ProjectInitializeVo projectInitializeVo, ProjectJoinMethodType joinMethod) {
        Project project = new Project();
        project.setUsername(projectInitializeVo.getUsername());
        Project savedProject = new Project();
        savedProject.setProjectId(PROJECT_ID);
        savedProject.setWorkspaceId(WORKSPACE_ID);
        savedProject.setInitializedBy(ACCOUNT_ID);
        savedProject.setJoinMethod(joinMethod);
        ProjectDto projectDto = new ProjectDto();
        when(projectConverter.map(projectInitializeVo)).thenReturn(project);
        when(projectRepository.saveAndFlush(project)).thenReturn(savedProject);
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_BACKLOG, LocaleType.TR)).thenReturn("Birikmis");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_NOT_STARTED, LocaleType.TR)).thenReturn("Baslanmadi");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_STARTED, LocaleType.TR)).thenReturn("Baslandi");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_COMPLETED, LocaleType.TR)).thenReturn("Tamamlandi");
        when(localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_CANCELLED, LocaleType.TR)).thenReturn("Iptal");
        when(projectDtoConverter.map(savedProject)).thenReturn(projectDto);
        return projectDto;
    }
}
