package co.jinear.core.service.project;

import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMediaService {

    private static final List<FileType> PROFILE_PICTURE_AND_COVER_IMAGE_FILE_TYPES = List.of(FileType.PROFILE_PIC, FileType.PROJECT_COVER_IMAGE);
    private static final BinaryOperator<AccessibleMediaDto> KEEP_NEWEST = (older, newer) -> newer;

    private final MediaOperationService mediaOperationService;
    private final MediaRetrieveService mediaRetrieveService;

    public AccessibleMediaDto changeProfilePicture(String projectId, String accountId, MultipartFile file) {
        log.info("Change project profile picture has started. projectId: {}, accountId: {}", projectId, accountId);
        InitializeMediaVo initializeMediaVo = mapInitializeVo(projectId, accountId, file, FileType.PROFILE_PIC);
        return mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(initializeMediaVo);
    }

    public Optional<AccessibleMediaDto> removeProfilePictureIfPresent(String projectId, String accountId) {
        log.info("Remove project profile picture if present has started. projectId: {}, accountId: {}", projectId, accountId);
        return mediaRetrieveService.retrieveProfilePictureOptional(projectId)
                .map(profilePicture -> mapRemoveVo(profilePicture, accountId))
                .map(mediaOperationService::deleteMedia);
    }

    public Optional<AccessibleMediaDto> retrieveCoverImageOptional(String projectId) {
        log.info("Retrieve project cover image optional has started. projectId: {}", projectId);
        return mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(projectId, FileType.PROJECT_COVER_IMAGE);
    }

    public AccessibleMediaDto changeCoverImage(String projectId, String accountId, MultipartFile file) {
        log.info("Change project cover image has started. projectId: {}, accountId: {}", projectId, accountId);
        InitializeMediaVo initializeMediaVo = mapInitializeVo(projectId, accountId, file, FileType.PROJECT_COVER_IMAGE);
        return mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(initializeMediaVo);
    }

    public Optional<AccessibleMediaDto> removeCoverImageIfPresent(String projectId, String accountId) {
        log.info("Remove project cover image if present has started. projectId: {}, accountId: {}", projectId, accountId);
        return retrieveCoverImageOptional(projectId)
                .map(coverImage -> mapRemoveVo(coverImage, accountId))
                .map(mediaOperationService::deleteMedia);
    }

    public void fillProfilePicturesAndCoverImages(List<ProjectDto> projectDtos) {
        log.info("Fill project profile pictures and cover images has started. projectCount: {}", projectDtos.size());
        List<String> projectIds = projectDtos.stream()
                .map(ProjectDto::getProjectId)
                .toList();
        List<AccessibleMediaDto> profilePicturesAndCoverImages = mediaRetrieveService.retrieveAllByRelatedObjectIds(projectIds, PROFILE_PICTURE_AND_COVER_IMAGE_FILE_TYPES);
        Map<String, AccessibleMediaDto> profilePicturesByProjectId = mapNewestOfFileTypeByProjectId(profilePicturesAndCoverImages, FileType.PROFILE_PIC);
        Map<String, AccessibleMediaDto> coverImagesByProjectId = mapNewestOfFileTypeByProjectId(profilePicturesAndCoverImages, FileType.PROJECT_COVER_IMAGE);
        projectDtos.forEach(projectDto -> {
            projectDto.setProfilePicture(profilePicturesByProjectId.get(projectDto.getProjectId()));
            projectDto.setCoverImage(coverImagesByProjectId.get(projectDto.getProjectId()));
        });
    }

    private Map<String, AccessibleMediaDto> mapNewestOfFileTypeByProjectId(List<AccessibleMediaDto> mediaFromOldestToNewest, FileType fileType) {
        return mediaFromOldestToNewest.stream()
                .filter(media -> fileType.equals(media.getFileType()))
                .collect(Collectors.toMap(AccessibleMediaDto::getRelatedObjectId, Function.identity(), KEEP_NEWEST));
    }

    private InitializeMediaVo mapInitializeVo(String projectId, String accountId, MultipartFile file, FileType fileType) {
        InitializeMediaVo initializeMediaVo = new InitializeMediaVo();
        initializeMediaVo.setOwnerId(accountId);
        initializeMediaVo.setRelatedObjectId(projectId);
        initializeMediaVo.setFile(file);
        initializeMediaVo.setFileType(fileType);
        initializeMediaVo.setMediaOwnerType(MediaOwnerType.PROJECT);
        initializeMediaVo.setVisibility(MediaVisibilityType.PUBLIC);
        return initializeMediaVo;
    }

    private RemoveMediaVo mapRemoveVo(AccessibleMediaDto media, String accountId) {
        RemoveMediaVo removeMediaVo = new RemoveMediaVo();
        removeMediaVo.setMediaId(media.getMediaId());
        removeMediaVo.setResponsibleAccountId(accountId);
        return removeMediaVo;
    }
}
