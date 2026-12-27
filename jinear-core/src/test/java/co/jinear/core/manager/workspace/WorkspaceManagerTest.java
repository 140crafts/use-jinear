package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.workspace.WorkspaceInitializeRequest;
import co.jinear.core.model.request.workspace.WorkspaceTitleUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.AccountWorkspacesResponse;
import co.jinear.core.model.response.workspace.WorkspaceBaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceDisplayPreferenceResponse;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.management.InstanceFlagService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.media.MediaValidator;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import co.jinear.core.service.workspace.WorkspaceInitializeService;
import co.jinear.core.service.workspace.WorkspaceMediaService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.WorkspaceUpdateService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceManagerTest extends BaseTest {

    private static final String SESSION_ID = "session-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String WORKSPACE_USERNAME = "acme";
    private static final String PROJECT_ID = "project-1";
    private static final String PROJECT_USERNAME = "eng";

    @Mock
    private WorkspaceInitializeService workspaceInitializeService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceInitializeVoConverter workspaceInitializeVoConverter;
    @Mock
    private MediaValidator mediaValidator;
    @Mock
    private WorkspaceMediaService workspaceMediaService;
    @Mock
    private EntityManager entityManager;
    @Mock
    private WorkspaceUpdateService workspaceUpdateService;
    @Mock
    private InstanceFlagService instanceFlagService;

    private WorkspaceManager workspaceManager;

    @BeforeEach
    void setUp() {
        workspaceManager = new WorkspaceManager(
                workspaceInitializeService,
                workspaceValidator,
                projectAccessValidator,
                workspaceRetrieveService,
                sessionInfoService,
                mediaRetrieveService,
                workspaceDisplayPreferenceService,
                projectRetrieveService,
                workspaceInitializeVoConverter,
                mediaValidator,
                workspaceMediaService,
                entityManager,
                workspaceUpdateService,
                instanceFlagService
        );
    }

    @Test
    void should_initialize_workspace_with_given_handle_and_without_random_suffix() {
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo("Acme Labs", "acme-labs");
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceInitializeVoConverter.map(request, ACCOUNT_ID, SESSION_ID)).thenReturn(workspaceInitializeVo);
        when(workspaceInitializeService.initializeWorkspace(workspaceInitializeVo)).thenReturn(workspaceDto);

        WorkspaceBaseResponse response = workspaceManager.initializeWorkspace(null, request);

        assertThat(response.getWorkspace()).isSameAs(workspaceDto);
        assertThat(workspaceInitializeVo.getHandle()).isEqualTo("acme-labs");
        assertThat(workspaceInitializeVo.getAppendRandomStrOnCollision()).isFalse();
        InOrder inOrder = Mockito.inOrder(instanceFlagService, sessionInfoService, workspaceInitializeService);
        inOrder.verify(instanceFlagService).validateFlagValueMatches(InstanceFlagType.WORKSPACE_INIT, Boolean.TRUE);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceInitializeService).initializeWorkspace(workspaceInitializeVo);
        verifyNoInteractions(mediaValidator, workspaceMediaService);
    }

    @Test
    void should_use_first_three_letters_of_title_as_handle_when_handle_is_missing() {
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo("Acme Labs", null);
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceInitializeVoConverter.map(request, ACCOUNT_ID, SESSION_ID)).thenReturn(workspaceInitializeVo);
        when(workspaceInitializeService.initializeWorkspace(workspaceInitializeVo)).thenReturn(workspaceDto);

        workspaceManager.initializeWorkspace(null, request);

        assertThat(workspaceInitializeVo.getHandle()).isEqualTo("Acm");
    }

    @Test
    void should_use_whole_title_as_handle_when_title_is_shorter_than_three_letters() {
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo("Ab", null);
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceInitializeVoConverter.map(request, ACCOUNT_ID, SESSION_ID)).thenReturn(workspaceInitializeVo);
        when(workspaceInitializeService.initializeWorkspace(workspaceInitializeVo)).thenReturn(workspaceDto);

        workspaceManager.initializeWorkspace(null, request);

        assertThat(workspaceInitializeVo.getHandle()).isEqualTo("Ab");
    }

    @Test
    void should_validate_and_store_logo_when_logo_is_present() {
        byte[] content = "png".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile logo = new MockMultipartFile("logo", "logo.png", "image/png", content);
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        WorkspaceInitializeVo workspaceInitializeVo = buildInitializeVo("Acme Labs", "acme-labs");
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(workspaceInitializeVoConverter.map(request, ACCOUNT_ID, SESSION_ID)).thenReturn(workspaceInitializeVo);
        when(workspaceInitializeService.initializeWorkspace(workspaceInitializeVo)).thenReturn(workspaceDto);
        when(workspaceMediaService.changeProfilePicture(logo, WORKSPACE_ID)).thenReturn(profilePicture);

        WorkspaceBaseResponse response = workspaceManager.initializeWorkspace(logo, request);

        assertThat(response.getWorkspace().getProfilePicture()).isSameAs(profilePicture);
        InOrder inOrder = Mockito.inOrder(mediaValidator, workspaceInitializeService, workspaceMediaService);
        inOrder.verify(mediaValidator).validateImageTypeAndSize(logo);
        inOrder.verify(mediaValidator).validateForSafeImage(logo);
        inOrder.verify(workspaceInitializeService).initializeWorkspace(workspaceInitializeVo);
        inOrder.verify(workspaceMediaService).changeProfilePicture(logo, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_workspace_initialization_is_disabled() {
        WorkspaceInitializeRequest request = new WorkspaceInitializeRequest();
        doThrow(new BusinessException()).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.WORKSPACE_INIT, Boolean.TRUE);

        assertThatThrownBy(() -> workspaceManager.initializeWorkspace(null, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(sessionInfoService, workspaceInitializeVoConverter, workspaceInitializeService);
    }

    @Test
    void should_retrieve_workspace_with_username_and_profile_picture_after_access_is_validated() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.of(profilePicture));

        WorkspaceBaseResponse response = workspaceManager.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME);

        assertThat(response.getWorkspace()).isSameAs(workspaceDto);
        assertThat(workspaceDto.getProfilePicture()).isSameAs(profilePicture);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
    }

    @Test
    void should_throw_exception_when_retrieving_workspace_with_username_without_access() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);

        assertThatThrownBy(() -> workspaceManager.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_retrieve_workspace_with_username_for_internal_caller_without_access_check() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.empty());

        WorkspaceBaseResponse response = workspaceManager.retrieveWorkspaceWithUsernameInternal(WORKSPACE_USERNAME);

        assertThat(response.getWorkspace()).isSameAs(workspaceDto);
        assertThat(workspaceDto.getProfilePicture()).isNull();
        verifyNoInteractions(sessionInfoService, workspaceValidator);
    }

    @Test
    void should_retrieve_workspace_with_id_after_access_is_validated() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.of(profilePicture));

        WorkspaceBaseResponse response = workspaceManager.retrieveWorkspaceWithId(WORKSPACE_ID);

        assertThat(response.getWorkspace().getProfilePicture()).isSameAs(profilePicture);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
    }

    @Test
    void should_throw_exception_when_retrieving_workspace_with_id_without_access() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);

        assertThatThrownBy(() -> workspaceManager.retrieveWorkspaceWithId(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_retrieve_workspace_with_id_for_internal_caller_without_access_check() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(WORKSPACE_ID)).thenReturn(Optional.of(profilePicture));

        WorkspaceBaseResponse response = workspaceManager.retrieveWorkspaceWithIdInternal(WORKSPACE_ID);

        assertThat(response.getWorkspace().getProfilePicture()).isSameAs(profilePicture);
        verifyNoInteractions(sessionInfoService, workspaceValidator);
    }

    @Test
    void should_retrieve_workspaces_of_an_account_for_internal_caller() {
        DetailedWorkspaceMemberDto membership = new DetailedWorkspaceMemberDto();
        List<DetailedWorkspaceMemberDto> memberships = List.of(membership);
        when(workspaceRetrieveService.retrieveAccountWorkspaces(ACCOUNT_ID)).thenReturn(memberships);

        AccountWorkspacesResponse response = workspaceManager.retrieveAccountWorkspacesInternal(ACCOUNT_ID);

        assertThat(response.getWorkspaces()).containsExactly(membership);
        verifyNoInteractions(sessionInfoService, workspaceValidator);
    }

    @Test
    void should_update_preferred_workspace_and_read_it_back_after_clearing_persistence_context() {
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspace(ACCOUNT_ID)).thenReturn(workspaceDisplayPreferenceDto);

        WorkspaceDisplayPreferenceResponse response = workspaceManager.updatePreferredWorkspace(WORKSPACE_ID);

        assertThat(response.getWorkspaceDisplayPreferenceDto()).isSameAs(workspaceDisplayPreferenceDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, workspaceDisplayPreferenceService, entityManager);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceDisplayPreferenceService).setAccountPreferredWorkspace(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(entityManager).clear();
        inOrder.verify(workspaceDisplayPreferenceService).retrieveAccountPreferredWorkspace(ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_updating_preferred_workspace_without_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceManager.updatePreferredWorkspace(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceDisplayPreferenceService, entityManager);
    }

    @Test
    void should_update_preferred_project_after_project_access_is_validated() {
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceDisplayPreferenceService.setAccountPreferredProjectId(ACCOUNT_ID, PROJECT_ID)).thenReturn(workspaceDisplayPreferenceDto);

        WorkspaceDisplayPreferenceResponse response = workspaceManager.updatePreferredProject(PROJECT_ID);

        assertThat(response.getWorkspaceDisplayPreferenceDto()).isSameAs(workspaceDisplayPreferenceDto);
        InOrder inOrder = Mockito.inOrder(projectAccessValidator, workspaceDisplayPreferenceService);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verify(workspaceDisplayPreferenceService).setAccountPreferredProjectId(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_updating_preferred_project_without_project_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> workspaceManager.updatePreferredProject(PROJECT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceDisplayPreferenceService);
    }

    @Test
    void should_update_preferred_workspace_with_workspace_username() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspace(ACCOUNT_ID)).thenReturn(workspaceDisplayPreferenceDto);

        WorkspaceDisplayPreferenceResponse response = workspaceManager.updatePreferredWorkspaceWithUsername(WORKSPACE_USERNAME);

        assertThat(response.getWorkspaceDisplayPreferenceDto()).isSameAs(workspaceDisplayPreferenceDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        verify(workspaceDisplayPreferenceService).setAccountPreferredWorkspace(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_update_preferred_project_with_workspace_and_project_usernames() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        when(workspaceRetrieveService.retrieveWorkspaceWithUsername(WORKSPACE_USERNAME)).thenReturn(workspaceDto);
        when(projectRetrieveService.retrieveActiveProjectByUsername(PROJECT_USERNAME, WORKSPACE_ID)).thenReturn(projectDto);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceDisplayPreferenceService.setAccountPreferredProjectId(ACCOUNT_ID, PROJECT_ID)).thenReturn(workspaceDisplayPreferenceDto);

        WorkspaceDisplayPreferenceResponse response = workspaceManager.updatePreferredProjectWithUsername(WORKSPACE_USERNAME, PROJECT_USERNAME);

        assertThat(response.getWorkspaceDisplayPreferenceDto()).isSameAs(workspaceDisplayPreferenceDto);
        verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
    }

    @Test
    void should_update_workspace_title() {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle("New Title");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        BaseResponse response = workspaceManager.updateTitle(WORKSPACE_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(workspaceValidator, workspaceUpdateService);
        inOrder.verify(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceUpdateService).updateWorkspaceTitle(WORKSPACE_ID, "New Title");
        verify(workspaceInitializeService, never()).initializeWorkspace(any());
    }

    @Test
    void should_not_update_workspace_title_without_admin_access() {
        WorkspaceTitleUpdateRequest request = new WorkspaceTitleUpdateRequest();
        request.setTitle("New Title");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceManager.updateTitle(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(workspaceUpdateService);
    }

    private WorkspaceInitializeVo buildInitializeVo(String title, String handle) {
        WorkspaceInitializeVo workspaceInitializeVo = new WorkspaceInitializeVo();
        workspaceInitializeVo.setTitle(title);
        workspaceInitializeVo.setHandle(handle);
        workspaceInitializeVo.setOwnerId(ACCOUNT_ID);
        return workspaceInitializeVo;
    }

    private WorkspaceDto buildWorkspaceDto() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        workspaceDto.setUsername(WORKSPACE_USERNAME);
        return workspaceDto;
    }
}
