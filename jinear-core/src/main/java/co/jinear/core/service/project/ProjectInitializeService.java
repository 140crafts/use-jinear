package co.jinear.core.service.project;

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
import co.jinear.core.system.NormalizeHelper;
import co.jinear.core.validator.project.ProjectValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectInitializeService {

    private final ProjectRepository projectRepository;
    private final ProjectValidator projectValidator;
    private final ProjectWorkflowStatusService projectWorkflowStatusService;
    private final LocaleStringService localeStringService;
    private final ProjectMemberSyncService projectMemberSyncService;
    private final ProjectConverter projectConverter;
    private final ProjectDtoConverter projectDtoConverter;
    private final ProjectMemberService projectMemberService;
    private final SlackService slackService;
    private final TaskQuickFilterOperationService taskQuickFilterOperationService;

    @Transactional
    public ProjectDto initializeProject(ProjectInitializeVo projectInitializeVo) {
        sanitizeTagAndUsername(projectInitializeVo);
        log.info("Initialize project has started. projectInitializeVo: {}", projectInitializeVo);
        validateProjectNameIsNotUsedInWorkspace(projectInitializeVo);
        validateProjectTagIsNotUsedInWorkspace(projectInitializeVo);
        validateProjectUsernameIsNotUsedInWorkspace(projectInitializeVo);
        Project project = projectConverter.map(projectInitializeVo);
        Project saved = projectRepository.saveAndFlush(project);
        checkAndSyncMembersWithWorkspace(saved);
        initializeDefaultWorkflow(saved.getProjectId(), saved.getWorkspaceId(), projectInitializeVo.getLocale());
        taskQuickFilterOperationService.initializeDefaultQuickFiltersOfNewProject(saved.getWorkspaceId(), saved.getProjectId());
        log.info("Initialize project has finished. projectId: {}", saved.getProjectId());
        slackService.sendEventMessage(String.format("New Project with username: %s", project.getUsername()));
        return projectDtoConverter.map(saved);
    }

    private void sanitizeTagAndUsername(ProjectInitializeVo projectInitializeVo) {
        log.info("Sanitize tag and username has started projectInitializeVo: {}", projectInitializeVo);
        if (Objects.isNull(projectInitializeVo.getTag())) {
            throw new BusinessException();
        }

        Optional.of(projectInitializeVo)
                .map(ProjectInitializeVo::getTag)
                .map(NormalizeHelper::normalizeUsernameReplaceSpaces)
                .ifPresent(projectInitializeVo::setTag);

        if (Objects.isNull(projectInitializeVo.getUsername())) {
            projectInitializeVo.setUsername(projectInitializeVo.getUsername());
        }

        Optional.of(projectInitializeVo)
                .map(ProjectInitializeVo::getUsername)
                .map(NormalizeHelper::normalizeUsernameReplaceSpaces)
                .ifPresent(projectInitializeVo::setUsername);
    }

    private void checkAndSyncMembersWithWorkspace(Project project) {
        assignInitializedByAccountToProject(project);
        if (ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE.equals(project.getJoinMethod())) {
            projectMemberSyncService.syncProjectMembersWithWorkspace(project.getProjectId(), project.getInitializedBy());
        }
    }

    private void assignInitializedByAccountToProject(Project project) {
        ProjectMemberAddVo projectMemberAddVo = new ProjectMemberAddVo();
        projectMemberAddVo.setAccountId(project.getInitializedBy());
        projectMemberAddVo.setProjectId(project.getProjectId());
        projectMemberAddVo.setRole(ProjectMemberRoleType.ADMIN);
        projectMemberService.addProjectMember(projectMemberAddVo);
    }

    private void validateProjectNameIsNotUsedInWorkspace(ProjectInitializeVo projectInitializeVo) {
        log.info("Validating project name is not used in workspace before.");
        projectValidator.validateProjectNameIsNotUsedInWorkspace(projectInitializeVo.getName(), projectInitializeVo.getWorkspaceId());
    }

    private void validateProjectTagIsNotUsedInWorkspace(ProjectInitializeVo projectInitializeVo) {
        log.info("Validating project tag is not used in workspace before.");
        projectValidator.validateProjectTagIsNotUsedInWorkspace(projectInitializeVo.getTag(), projectInitializeVo.getWorkspaceId());
    }

    private void validateProjectUsernameIsNotUsedInWorkspace(ProjectInitializeVo projectInitializeVo) {
        log.info("Validating project username is not used in workspace before.");
        String projectUsernameCandid = Optional.of(projectInitializeVo)
                .map(ProjectInitializeVo::getUsername)
                .orElseThrow(BusinessException::new);
        projectValidator.validateProjectUsernameIsNotUsedInWorkspace(projectUsernameCandid, projectInitializeVo.getWorkspaceId());
    }

    private void initializeDefaultWorkflow(String projectId, String workspaceId, LocaleType locale) {
        log.info("Initialize default project workflow statuses has started for projectId: {}, locale: {}", projectId, locale);
        projectWorkflowStatusService.initializeProjectWorkflowStatus(new InitializeProjectWorkflowStatusVo(
                projectId,
                workspaceId,
                ProjectWorkflowStateGroup.BACKLOG,
                localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_BACKLOG, locale)));
        projectWorkflowStatusService.initializeProjectWorkflowStatus(new InitializeProjectWorkflowStatusVo(
                projectId,
                workspaceId,
                ProjectWorkflowStateGroup.NOT_STARTED,
                localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_NOT_STARTED, locale)));
        projectWorkflowStatusService.initializeProjectWorkflowStatus(new InitializeProjectWorkflowStatusVo(
                projectId,
                workspaceId,
                ProjectWorkflowStateGroup.STARTED,
                localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_STARTED, locale)));
        projectWorkflowStatusService.initializeProjectWorkflowStatus(new InitializeProjectWorkflowStatusVo(
                projectId,
                workspaceId,
                ProjectWorkflowStateGroup.COMPLETED,
                localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_COMPLETED, locale)));
        projectWorkflowStatusService.initializeProjectWorkflowStatus(new InitializeProjectWorkflowStatusVo(
                projectId,
                workspaceId,
                ProjectWorkflowStateGroup.CANCELLED,
                localeStringService.retrieveLocalString(LocaleStringType.PROJECT_WORKFLOW_STATUS_CANCELLED, locale)));
        log.info("Initialize default project workflow statuses has finished for projectId: {}, locale: {}", projectId, locale);
    }


}
