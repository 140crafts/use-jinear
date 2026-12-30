package co.jinear.core.manager.richtext;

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
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URL;

@Slf4j
@Service
@RequiredArgsConstructor
public class RichTextImageManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceMemberService workspaceMemberService;
    private final WorkspaceTierValidator workspaceTierValidator;
    private final MediaOperationService mediaOperationService;
    private final MediaRetrieveService mediaRetrieveService;
    private final MediaValidator mediaValidator;
    private final WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;
    private final RichTextTaskImageAccessValidator richTextTaskImageAccessValidator;

    public RichTextTempImageResponse upload(String workspaceId, MultipartFile file) {
        String currentAccountId = sessionInfoService.currentAccountId();
        validateAccountAndWorkspaceTier(workspaceId, currentAccountId);
        log.info("Upload temp rich text image has started. currentAccountId: {}", currentAccountId);
        AccessibleMediaDto accessibleMediaDto = initializeMedia(file, currentAccountId, workspaceId, MediaVisibilityType.PUBLIC);
        return mapResponse(accessibleMediaDto);
    }

    public RichTextTaskImageUploadResponse uploadTaskImage(String workspaceId, MultipartFile file) {
        String currentAccountId = sessionInfoService.currentAccountId();
        validateAccountAndWorkspaceTier(workspaceId, currentAccountId);
        mediaValidator.validateImageTypeAndSize(file);
        mediaValidator.validateImageContent(file);
        workspaceMediaLimitQueryService.validateWorkspaceStorageLimitNotExceeded(workspaceId, file.getSize());
        log.info("Upload rich text image of task has started. currentAccountId: {}", currentAccountId);
        AccessibleMediaDto accessibleMediaDto = initializeMedia(file, currentAccountId, workspaceId, MediaVisibilityType.PRIVATE);
        return new RichTextTaskImageUploadResponse(accessibleMediaDto.getMediaId());
    }

    public void downloadTaskImage(HttpServletResponse response, String mediaId) throws IOException {
        String currentAccountId = sessionInfoService.currentAccountId();
        RichTextImageDto richTextImageDto = mediaRetrieveService.retrievePrivateRichTextImage(mediaId);
        richTextTaskImageAccessValidator.validateTaskImageAccess(currentAccountId, richTextImageDto);
        log.info("Download rich text image of task has started. currentAccountId: {}, mediaId: {}", currentAccountId, mediaId);
        URL redirectUrl = mediaRetrieveService.retrievePresignedPublicDownloadLink(richTextImageDto.getMedia());
        response.sendRedirect(redirectUrl.toString());
    }

    private void validateAccountAndWorkspaceTier(String workspaceId, String currentAccountId) {
        workspaceMemberService.validateAccountWorkspaceMember(currentAccountId, workspaceId);
        workspaceTierValidator.validateWorkspaceHasFileUploadAccess(workspaceId);
    }

    private RichTextTempImageResponse mapResponse(AccessibleMediaDto accessibleMediaDto) {
        RichTextTempImageResponse richTextTempImageResponse = new RichTextTempImageResponse();
        richTextTempImageResponse.setAccessibleMediaDto(accessibleMediaDto);
        return richTextTempImageResponse;
    }

    private AccessibleMediaDto initializeMedia(MultipartFile file, String currentAccountId, String workspaceId, MediaVisibilityType visibility) {
        InitializeMediaVo initializeMediaVo = new InitializeMediaVo();
        initializeMediaVo.setOwnerId(workspaceId);
        initializeMediaVo.setRelatedObjectId(currentAccountId);
        initializeMediaVo.setFile(file);
        initializeMediaVo.setFileType(FileType.RICH_TEXT_IMAGE);
        initializeMediaVo.setMediaOwnerType(MediaOwnerType.RICH_TEXT);
        initializeMediaVo.setVisibility(visibility);
        initializeMediaVo.setOwnershipStatus(MediaFileOwnershipStatusType.WAITING);
        return mediaOperationService.initializeMedia(initializeMediaVo);
    }
}
