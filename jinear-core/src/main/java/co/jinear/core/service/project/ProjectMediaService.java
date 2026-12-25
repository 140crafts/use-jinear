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

    private static final List<FileType> PROFILE_PICTURE_FILE_TYPES = List.of(FileType.PROFILE_PIC);
    private static final BinaryOperator<AccessibleMediaDto> KEEP_NEWEST = (older, newer) -> newer;

    private final MediaOperationService mediaOperationService;
    private final MediaRetrieveService mediaRetrieveService;

    public AccessibleMediaDto changeProfilePicture(String projectId, String accountId, MultipartFile file) {
        log.info("Change project profile picture has started. projectId: {}, accountId: {}", projectId, accountId);
        InitializeMediaVo initializeMediaVo = mapInitializeVo(projectId, accountId, file);
        return mediaOperationService.changeProfilePicture(initializeMediaVo);
    }

    public Optional<AccessibleMediaDto> removeProfilePictureIfPresent(String projectId, String accountId) {
        log.info("Remove project profile picture if present has started. projectId: {}, accountId: {}", projectId, accountId);
        return mediaRetrieveService.retrieveProfilePictureOptional(projectId)
                .map(profilePicture -> mapRemoveVo(profilePicture, accountId))
                .map(mediaOperationService::deleteMedia);
    }

    public void fillProfilePictures(List<ProjectDto> projectDtos) {
        log.info("Fill project profile pictures has started. projectCount: {}", projectDtos.size());
        List<String> projectIds = projectDtos.stream()
                .map(ProjectDto::getProjectId)
                .toList();
        Map<String, AccessibleMediaDto> profilePicturesByProjectId = mediaRetrieveService.retrieveAllByRelatedObjectIds(projectIds, PROFILE_PICTURE_FILE_TYPES)
                .stream()
                .collect(Collectors.toMap(AccessibleMediaDto::getRelatedObjectId, Function.identity(), KEEP_NEWEST));
        projectDtos.forEach(projectDto -> projectDto.setProfilePicture(profilePicturesByProjectId.get(projectDto.getProjectId())));
    }

    private InitializeMediaVo mapInitializeVo(String projectId, String accountId, MultipartFile file) {
        InitializeMediaVo initializeMediaVo = new InitializeMediaVo();
        initializeMediaVo.setOwnerId(accountId);
        initializeMediaVo.setRelatedObjectId(projectId);
        initializeMediaVo.setFile(file);
        initializeMediaVo.setFileType(FileType.PROFILE_PIC);
        initializeMediaVo.setMediaOwnerType(MediaOwnerType.PROJECT);
        initializeMediaVo.setVisibility(MediaVisibilityType.PUBLIC);
        return initializeMediaVo;
    }

    private RemoveMediaVo mapRemoveVo(AccessibleMediaDto profilePicture, String accountId) {
        RemoveMediaVo removeMediaVo = new RemoveMediaVo();
        removeMediaVo.setMediaId(profilePicture.getMediaId());
        removeMediaVo.setResponsibleAccountId(accountId);
        return removeMediaVo;
    }
}
