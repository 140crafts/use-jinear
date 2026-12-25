package co.jinear.core.service.workspace;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.username.UsernameDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.username.UsernameRelatedObjectType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.vo.notebook.NotebookInitializeVo;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import co.jinear.core.model.vo.username.InitializeUsernameVo;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.model.vo.workspace.WorkspaceSettingsInitializeVo;
import co.jinear.core.repository.WorkspaceRepository;
import co.jinear.core.service.note.notebook.NotebookOperationService;
import co.jinear.core.service.slack.SlackService;
import co.jinear.core.service.project.ProjectInitializeService;
import co.jinear.core.service.username.UsernameService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.system.NormalizeHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceInitializeService {

    private final WorkspaceRepository workspaceRepository;
    private final UsernameService usernameService;
    private final WorkspaceSettingService workspaceSettingService;
    private final WorkspaceMemberService workspaceMemberService;
    private final WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    private final ProjectInitializeService projectInitializeService;
    private final NotebookOperationService notebookOperationService;
    private final SlackService slackService;
    private final GenericJinearProperties genericJinearProperties;

    @Transactional
    public WorkspaceDto initializeWorkspace(WorkspaceInitializeVo workspaceInitializeVo) {
        log.info("Initialize workspace has started. workspaceInitializeVo: {}", workspaceInitializeVo);
        Workspace workspace = saveWorkspace(workspaceInitializeVo);
        UsernameDto usernameDto = assignUsername(workspaceInitializeVo, workspace);
        WorkspaceSettingDto workspaceSettingDto = initializeSettings(workspaceInitializeVo, workspace);
        assignOwner(workspaceInitializeVo, workspace);
        ProjectDto initialProjectDto = createInitialProject(workspace, workspaceInitializeVo);
        createInitialNotebook(workspace, usernameDto, workspaceInitializeVo);
        setAsDefaultWorkspace(workspaceInitializeVo.getOwnerId(), initialProjectDto);
        slackService.sendEventMessage(String.format("New Workspace with username: %s", usernameDto.getUsername()));
        return mapValues(workspace, usernameDto, workspaceSettingDto);
    }

    private void setAsDefaultWorkspace(String ownerId, ProjectDto initialProjectDto) {
        workspaceDisplayPreferenceService.setAccountPreferredWorkspace(ownerId, initialProjectDto.getWorkspaceId());
        workspaceDisplayPreferenceService.setAccountPreferredProjectId(ownerId, initialProjectDto.getProjectId());
    }

    private ProjectDto createInitialProject(Workspace workspace, WorkspaceInitializeVo workspaceInitializeVo) {
        log.info("Create initial project has started for workspaceId: {}", workspace.getWorkspaceId());

        String projectTag = NormalizeHelper.normalizeStrictly(workspace.getTitle());
        projectTag = projectTag.substring(0, Math.min(projectTag.length(), 3));

        String projectUsername = NormalizeHelper.normalizeStrictly(workspace.getTitle());
        projectUsername = projectUsername.substring(0, Math.min(projectTag.length(), 3));

        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        projectInitializeVo.setWorkspaceId(workspace.getWorkspaceId());
        projectInitializeVo.setName(workspace.getTitle());
        projectInitializeVo.setTag(projectTag);
        projectInitializeVo.setUsername(projectUsername);
        projectInitializeVo.setVisibility(ProjectVisibilityType.VISIBLE);
        projectInitializeVo.setJoinMethod(ProjectJoinMethodType.SYNC_MEMBERS_WITH_WORKSPACE);
        projectInitializeVo.setTaskVisibility(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        projectInitializeVo.setLocale(workspaceInitializeVo.getLocale());
        projectInitializeVo.setInitializedBy(workspaceInitializeVo.getOwnerId());
        return projectInitializeService.initializeProject(projectInitializeVo);
    }

    private void createInitialNotebook(Workspace workspace, UsernameDto usernameDto, WorkspaceInitializeVo workspaceInitializeVo) {
        log.info("Create initial notebook has started for workspaceId: {}", workspace.getWorkspaceId());
        NotebookInitializeVo notebookInitializeVo = new NotebookInitializeVo();
        notebookInitializeVo.setWorkspaceId(workspace.getWorkspaceId());
        notebookInitializeVo.setOwnerId(workspaceInitializeVo.getOwnerId());
        notebookInitializeVo.setOwnerSessionId(workspaceInitializeVo.getOwnerSessionId());
        notebookInitializeVo.setTitle(usernameDto.getUsername());
        notebookInitializeVo.setVisibility(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
        notebookOperationService.initialize(notebookInitializeVo);
    }

    private void assignOwner(WorkspaceInitializeVo workspaceInitializeVo, Workspace workspace) {
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = new InitializeWorkspaceMemberVo();
        initializeWorkspaceMemberVo.setAccountId(workspaceInitializeVo.getOwnerId());
        initializeWorkspaceMemberVo.setWorkspaceId(workspace.getWorkspaceId());
        initializeWorkspaceMemberVo.setRole(WorkspaceAccountRoleType.OWNER);
        workspaceMemberService.initializeWorkspaceMember(initializeWorkspaceMemberVo);
    }

    private WorkspaceSettingDto initializeSettings(WorkspaceInitializeVo workspaceInitializeVo, Workspace workspace) {
        WorkspaceSettingsInitializeVo workspaceSettingsInitializeVo = new WorkspaceSettingsInitializeVo();
        workspaceSettingsInitializeVo.setWorkspaceId(workspace.getWorkspaceId());
        workspaceSettingsInitializeVo.setVisibility(workspaceInitializeVo.getVisibility());
        workspaceSettingsInitializeVo.setJoinType(workspaceInitializeVo.getJoinType());
        return workspaceSettingService.initializeWorkspaceSettings(workspaceSettingsInitializeVo);
    }

    private UsernameDto assignUsername(WorkspaceInitializeVo workspaceInitializeVo, Workspace workspace) {
        Boolean appendRandomStrOnCollision = Optional.of(workspaceInitializeVo)
                .map(WorkspaceInitializeVo::getAppendRandomStrOnCollision)
                .orElse(Boolean.TRUE);
        InitializeUsernameVo initializeUsernameVo = new InitializeUsernameVo();
        initializeUsernameVo.setRelatedObjectId(workspace.getWorkspaceId());
        initializeUsernameVo.setRelatedObjectType(UsernameRelatedObjectType.WORKSPACE);
        initializeUsernameVo.setUsername(workspaceInitializeVo.getHandle());
        initializeUsernameVo.setAppendRandomStrOnCollision(appendRandomStrOnCollision);
        return usernameService.assignUsername(initializeUsernameVo);
    }

    private Workspace saveWorkspace(WorkspaceInitializeVo workspaceInitializeVo) {
        WorkspaceTier tier = Boolean.TRUE.equals(genericJinearProperties.getRemovePricing()) ? WorkspaceTier.PRO : WorkspaceTier.BASIC;
        Workspace workspace = new Workspace();
        workspace.setTitle(workspaceInitializeVo.getTitle());
        workspace.setDescription(workspaceInitializeVo.getDescription());
        workspace.setTier(tier);
        return workspaceRepository.saveAndFlush(workspace);
    }

    private WorkspaceDto mapValues(Workspace workspace, UsernameDto usernameDto, WorkspaceSettingDto workspaceSettingDto) {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(workspace.getWorkspaceId());
        workspaceDto.setTitle(workspace.getTitle());
        workspaceDto.setDescription(workspace.getDescription());
        workspaceDto.setTier(workspace.getTier());
        workspaceDto.setUsername(usernameDto.getUsername());
        workspaceDto.setSettings(workspaceSettingDto);
        return workspaceDto;
    }
}
