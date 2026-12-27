package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.workspace.WorkspaceMediaUsageDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceMediaLimitResponse;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaValidator;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.validator.workspace.WorkspaceMediaLimitQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceMediaManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final List<WorkspaceAccountRoleType> ADMIN_ROLES = List.of(WorkspaceAccountRoleType.OWNER, WorkspaceAccountRoleType.ADMIN);

    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private MediaValidator mediaValidator;
    @Mock
    private WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;

    private WorkspaceMediaManager workspaceMediaManager;

    @BeforeEach
    void setUp() {
        workspaceMediaManager = new WorkspaceMediaManager(
                mediaOperationService,
                workspaceMemberService,
                sessionInfoService,
                mediaValidator,
                workspaceMediaLimitQueryService
        );
    }

    @Test
    void should_change_workspace_profile_picture_as_public_profile_picture_of_workspace() {
        MockMultipartFile file = new MockMultipartFile("file", "logo.png", "image/png", new byte[]{1, 2, 3});
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);

        BaseResponse response = workspaceMediaManager.changeWorkspaceProfilePicture(file, WORKSPACE_ID);

        assertThat(response).isNotNull();
        ArgumentCaptor<InitializeMediaVo> voCaptor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, mediaValidator, mediaOperationService);
        inOrder.verify(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);
        inOrder.verify(mediaValidator).validateImageTypeAndSize(file);
        inOrder.verify(mediaValidator).validateForSafeImage(file);
        inOrder.verify(mediaOperationService).initializeMediaAndDeletePreviousOfSameFileType(voCaptor.capture());
        InitializeMediaVo initializeMediaVo = voCaptor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeMediaVo.getFile()).isSameAs(file);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.PROFILE_PIC);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.WORKSPACE);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(initializeMediaVo.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.OWNED);
    }

    @Test
    void should_throw_exception_when_changing_profile_picture_without_owner_or_admin_role() {
        MockMultipartFile file = new MockMultipartFile("file", "logo.png", "image/png", new byte[]{1, 2, 3});
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceMemberService).validateAccountHasRoleInWorkspace(ACCOUNT_ID, WORKSPACE_ID, ADMIN_ROLES);

        assertThatThrownBy(() -> workspaceMediaManager.changeWorkspaceProfilePicture(file, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(mediaValidator, mediaOperationService);
    }

    @Test
    void should_throw_exception_when_profile_picture_is_not_a_safe_image() {
        MockMultipartFile file = new MockMultipartFile("file", "logo.exe", "application/octet-stream", new byte[]{1});
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("media.file-not-allowed")).when(mediaValidator).validateForSafeImage(file);

        assertThatThrownBy(() -> workspaceMediaManager.changeWorkspaceProfilePicture(file, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_retrieve_workspace_media_usage_and_limits() {
        WorkspaceMediaUsageDto workspaceMediaUsageDto = new WorkspaceMediaUsageDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceMediaLimitQueryService.retrieveWorkspaceMediaUsage(WORKSPACE_ID)).thenReturn(workspaceMediaUsageDto);

        WorkspaceMediaLimitResponse response = workspaceMediaManager.retrieveLimits(WORKSPACE_ID);

        assertThat(response.getWorkspaceMediaUsageDto()).isSameAs(workspaceMediaUsageDto);
        verify(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_account_outside_workspace_retrieves_limits() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceMediaManager.retrieveLimits(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(workspaceMediaLimitQueryService);
    }
}
