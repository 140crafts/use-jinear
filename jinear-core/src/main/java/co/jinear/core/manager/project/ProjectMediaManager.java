package co.jinear.core.manager.project;

import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.media.MediaValidator;
import co.jinear.core.service.project.ProjectActivityService;
import co.jinear.core.service.project.ProjectMediaService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMediaManager {

    private final SessionInfoService sessionInfoService;
    private final ProjectAccessValidator projectAccessValidator;
    private final MediaValidator mediaValidator;
    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectMediaService projectMediaService;
    private final MediaRetrieveService mediaRetrieveService;
    private final ProjectActivityService projectActivityService;

    public BaseResponse changeProjectProfilePicture(String projectId, MultipartFile file) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        mediaValidator.validateImageTypeAndSize(file);
        mediaValidator.validateForSafeImage(file);
        log.info("Change project profile picture has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        AccessibleMediaDto profilePictureBeforeChange = mediaRetrieveService.retrieveProfilePictureOptional(projectId).orElse(null);
        AccessibleMediaDto profilePictureAfterChange = projectMediaService.changeProfilePicture(projectId, currentAccountId, file);
        projectActivityService.initializeProjectProfilePictureChangedActivity(currentAccountId, currentAccountSessionId, projectDto, profilePictureBeforeChange, profilePictureAfterChange);
        return new BaseResponse();
    }

    public BaseResponse removeProjectProfilePicture(String projectId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        log.info("Remove project profile picture has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        Optional<AccessibleMediaDto> removedProfilePicture = projectMediaService.removeProfilePictureIfPresent(projectId, currentAccountId);
        projectActivityService.initializeProjectProfilePictureChangedActivity(currentAccountId, currentAccountSessionId, projectDto, removedProfilePicture.orElse(null), null);
        return new BaseResponse();
    }

    public BaseResponse changeProjectCoverImage(String projectId, MultipartFile file) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        mediaValidator.validateImageTypeAndSize(file);
        mediaValidator.validateForSafeImage(file);
        log.info("Change project cover image has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        AccessibleMediaDto coverImageBeforeChange = projectMediaService.retrieveCoverImageOptional(projectId).orElse(null);
        AccessibleMediaDto coverImageAfterChange = projectMediaService.changeCoverImage(projectId, currentAccountId, file);
        projectActivityService.initializeProjectCoverImageChangedActivity(currentAccountId, currentAccountSessionId, projectDto, coverImageBeforeChange, coverImageAfterChange);
        return new BaseResponse();
    }

    public BaseResponse removeProjectCoverImage(String projectId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        projectAccessValidator.validateProjectAdminAccess(currentAccountId, projectId);
        log.info("Remove project cover image has started. currentAccountId: {}, projectId: {}", currentAccountId, projectId);
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        Optional<AccessibleMediaDto> removedCoverImage = projectMediaService.removeCoverImageIfPresent(projectId, currentAccountId);
        projectActivityService.initializeProjectCoverImageChangedActivity(currentAccountId, currentAccountSessionId, projectDto, removedCoverImage.orElse(null), null);
        return new BaseResponse();
    }
}
