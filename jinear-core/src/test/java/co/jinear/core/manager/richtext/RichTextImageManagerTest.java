package co.jinear.core.manager.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.richtext.RichTextImageDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileOwnershipStatusType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.response.richtext.RichTextTaskImageUploadResponse;
import co.jinear.core.model.response.richtext.RichTextTempImageResponse;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.media.MediaValidator;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.validator.richtext.RichTextTaskImageAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceMediaLimitQueryService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextImageManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MEDIA_ID = "media-1";
    private static final String PRESIGNED_URL = "https://files.jinear.test/private/diagram.png?signature=1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private MediaValidator mediaValidator;
    @Mock
    private WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;
    @Mock
    private RichTextTaskImageAccessValidator richTextTaskImageAccessValidator;

    private RichTextImageManager richTextImageManager;

    @BeforeEach
    void setUp() {
        richTextImageManager = new RichTextImageManager(
                sessionInfoService,
                workspaceMemberService,
                workspaceTierValidator,
                mediaOperationService,
                mediaRetrieveService,
                mediaValidator,
                workspaceMediaLimitQueryService,
                richTextTaskImageAccessValidator
        );
    }

    @Test
    void should_upload_image_as_public_rich_text_media_waiting_for_an_owner() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", new byte[]{1, 2, 3});
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(mediaOperationService.initializeMedia(any(InitializeMediaVo.class))).thenReturn(accessibleMediaDto);

        RichTextTempImageResponse response = richTextImageManager.upload(WORKSPACE_ID, file);

        assertThat(response.getAccessibleMediaDto()).isSameAs(accessibleMediaDto);
        ArgumentCaptor<InitializeMediaVo> initializeMediaVoCaptor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceTierValidator, mediaOperationService);
        inOrder.verify(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceTierValidator).validateWorkspaceHasFileUploadAccess(WORKSPACE_ID);
        inOrder.verify(mediaOperationService).initializeMedia(initializeMediaVoCaptor.capture());
        InitializeMediaVo initializeMediaVo = initializeMediaVoCaptor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeMediaVo.getFile()).isSameAs(file);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.RICH_TEXT_IMAGE);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.RICH_TEXT);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
        assertThat(initializeMediaVo.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.WAITING);
    }

    @Test
    void should_throw_exception_when_account_is_not_a_workspace_member() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", new byte[]{1, 2, 3});
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> richTextImageManager.upload(WORKSPACE_ID, file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.not-a-member");

        verifyNoInteractions(workspaceTierValidator);
        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_throw_exception_when_workspace_tier_has_no_file_upload_access() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", new byte[]{1, 2, 3});
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceTierValidator).validateWorkspaceHasFileUploadAccess(WORKSPACE_ID);

        assertThatThrownBy(() -> richTextImageManager.upload(WORKSPACE_ID, file))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_upload_task_image_as_private_after_all_checks() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", new byte[]{1, 2, 3});
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setMediaId(MEDIA_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(mediaOperationService.initializeMedia(any(InitializeMediaVo.class))).thenReturn(accessibleMediaDto);

        RichTextTaskImageUploadResponse response = richTextImageManager.uploadTaskImage(WORKSPACE_ID, file);

        assertThat(response.getMediaId()).isEqualTo(MEDIA_ID);
        ArgumentCaptor<InitializeMediaVo> initializeMediaVoCaptor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        InOrder inOrder = Mockito.inOrder(workspaceMemberService, workspaceTierValidator, mediaValidator, workspaceMediaLimitQueryService, mediaOperationService);
        inOrder.verify(workspaceMemberService).validateAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceTierValidator).validateWorkspaceHasFileUploadAccess(WORKSPACE_ID);
        inOrder.verify(mediaValidator).validateImageTypeAndSize(file);
        inOrder.verify(mediaValidator).validateImageContent(file);
        inOrder.verify(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 3L);
        inOrder.verify(mediaOperationService).initializeMedia(initializeMediaVoCaptor.capture());
        InitializeMediaVo initializeMediaVo = initializeMediaVoCaptor.getValue();
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PRIVATE);
        assertThat(initializeMediaVo.getOwnershipStatus()).isEqualTo(MediaFileOwnershipStatusType.WAITING);
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_not_store_task_image_when_workspace_storage_is_full() {
        MockMultipartFile file = new MockMultipartFile("file", "diagram.png", "image/png", new byte[]{1, 2, 3});
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.max-file-size-reached")).when(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 3L);

        assertThatThrownBy(() -> richTextImageManager.uploadTaskImage(WORKSPACE_ID, file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.max-file-size-reached");

        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_redirect_to_a_presigned_link_when_account_can_open_the_task_image() throws Exception {
        RichTextImageDto richTextImageDto = buildRichTextImageDto();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(mediaRetrieveService.retrievePrivateRichTextImage(MEDIA_ID)).thenReturn(richTextImageDto);
        when(mediaRetrieveService.retrievePresignedPublicDownloadLink(richTextImageDto.getMedia())).thenReturn(URI.create(PRESIGNED_URL).toURL());

        richTextImageManager.downloadTaskImage(response, MEDIA_ID);

        verify(richTextTaskImageAccessValidator).validateTaskImageAccess(ACCOUNT_ID, richTextImageDto);
        assertThat(response.getRedirectedUrl()).isEqualTo(PRESIGNED_URL);
    }

    @Test
    void should_not_create_a_link_when_account_can_not_open_the_task_image() {
        RichTextImageDto richTextImageDto = buildRichTextImageDto();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(mediaRetrieveService.retrievePrivateRichTextImage(MEDIA_ID)).thenReturn(richTextImageDto);
        doThrow(new NoAccessException()).when(richTextTaskImageAccessValidator).validateTaskImageAccess(ACCOUNT_ID, richTextImageDto);

        assertThatThrownBy(() -> richTextImageManager.downloadTaskImage(response, MEDIA_ID))
                .isInstanceOf(NoAccessException.class);

        verify(mediaRetrieveService, never()).retrievePresignedPublicDownloadLink(any());
        assertThat(response.getRedirectedUrl()).isNull();
    }

    private RichTextImageDto buildRichTextImageDto() {
        RichTextImageDto richTextImageDto = new RichTextImageDto();
        richTextImageDto.setMedia(new AccessibleMediaDto());
        return richTextImageDto;
    }
}
