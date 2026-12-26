package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMediaServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
    private static final String MEDIA_ID = "media-1";

    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private MultipartFile file;
    @Captor
    private ArgumentCaptor<InitializeMediaVo> initializeMediaVoCaptor;
    @Captor
    private ArgumentCaptor<RemoveMediaVo> removeMediaVoCaptor;

    private ProjectMediaService projectMediaService;

    @BeforeEach
    void setUp() {
        projectMediaService = new ProjectMediaService(mediaOperationService, mediaRetrieveService);
    }

    @Test
    void should_store_profile_picture_as_public_media_of_project() {
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        when(mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(any())).thenReturn(profilePicture);

        AccessibleMediaDto result = projectMediaService.changeProfilePicture(PROJECT_ID, ACCOUNT_ID, file);

        assertThat(result).isSameAs(profilePicture);
        verify(mediaOperationService).initializeMediaAndDeletePreviousOfSameFileType(initializeMediaVoCaptor.capture());
        InitializeMediaVo initializeMediaVo = initializeMediaVoCaptor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(PROJECT_ID);
        assertThat(initializeMediaVo.getFile()).isSameAs(file);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.PROFILE_PIC);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.PROJECT);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
    }

    @Test
    void should_remove_profile_picture_when_project_has_one() {
        AccessibleMediaDto profilePicture = buildMedia(PROJECT_ID, MEDIA_ID, FileType.PROFILE_PIC);
        when(mediaRetrieveService.retrieveProfilePictureOptional(PROJECT_ID)).thenReturn(Optional.of(profilePicture));
        when(mediaOperationService.deleteMedia(any())).thenReturn(profilePicture);

        Optional<AccessibleMediaDto> result = projectMediaService.removeProfilePictureIfPresent(PROJECT_ID, ACCOUNT_ID);

        assertThat(result).contains(profilePicture);
        verify(mediaOperationService).deleteMedia(removeMediaVoCaptor.capture());
        assertThat(removeMediaVoCaptor.getValue().getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(removeMediaVoCaptor.getValue().getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_not_remove_anything_when_project_has_no_profile_picture() {
        when(mediaRetrieveService.retrieveProfilePictureOptional(PROJECT_ID)).thenReturn(Optional.empty());

        Optional<AccessibleMediaDto> result = projectMediaService.removeProfilePictureIfPresent(PROJECT_ID, ACCOUNT_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_fill_newest_profile_picture_and_cover_image_of_each_project_with_one_query() {
        ProjectDto projectWithBoth = buildProject(PROJECT_ID);
        ProjectDto projectWithOnlyCoverImage = buildProject(OTHER_PROJECT_ID);
        AccessibleMediaDto olderPicture = buildMedia(PROJECT_ID, "media-0", FileType.PROFILE_PIC);
        AccessibleMediaDto newerPicture = buildMedia(PROJECT_ID, MEDIA_ID, FileType.PROFILE_PIC);
        AccessibleMediaDto olderCoverImage = buildMedia(PROJECT_ID, "cover-0", FileType.PROJECT_COVER_IMAGE);
        AccessibleMediaDto newerCoverImage = buildMedia(PROJECT_ID, "cover-1", FileType.PROJECT_COVER_IMAGE);
        AccessibleMediaDto coverImageOfOtherProject = buildMedia(OTHER_PROJECT_ID, "cover-2", FileType.PROJECT_COVER_IMAGE);
        when(mediaRetrieveService.retrieveAllByRelatedObjectIds(List.of(PROJECT_ID, OTHER_PROJECT_ID), List.of(FileType.PROFILE_PIC, FileType.PROJECT_COVER_IMAGE)))
                .thenReturn(List.of(olderPicture, olderCoverImage, newerPicture, newerCoverImage, coverImageOfOtherProject));

        projectMediaService.fillProfilePicturesAndCoverImages(List.of(projectWithBoth, projectWithOnlyCoverImage));

        assertThat(projectWithBoth.getProfilePicture()).isSameAs(newerPicture);
        assertThat(projectWithBoth.getCoverImage()).isSameAs(newerCoverImage);
        assertThat(projectWithOnlyCoverImage.getProfilePicture()).isNull();
        assertThat(projectWithOnlyCoverImage.getCoverImage()).isSameAs(coverImageOfOtherProject);
    }

    @Test
    void should_store_cover_image_as_public_media_of_project() {
        AccessibleMediaDto coverImage = new AccessibleMediaDto();
        when(mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(any())).thenReturn(coverImage);

        AccessibleMediaDto result = projectMediaService.changeCoverImage(PROJECT_ID, ACCOUNT_ID, file);

        assertThat(result).isSameAs(coverImage);
        verify(mediaOperationService).initializeMediaAndDeletePreviousOfSameFileType(initializeMediaVoCaptor.capture());
        InitializeMediaVo initializeMediaVo = initializeMediaVoCaptor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(PROJECT_ID);
        assertThat(initializeMediaVo.getFile()).isSameAs(file);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.PROJECT_COVER_IMAGE);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.PROJECT);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
    }

    @Test
    void should_remove_cover_image_when_project_has_one() {
        AccessibleMediaDto coverImage = buildMedia(PROJECT_ID, MEDIA_ID, FileType.PROJECT_COVER_IMAGE);
        when(mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(PROJECT_ID, FileType.PROJECT_COVER_IMAGE)).thenReturn(Optional.of(coverImage));
        when(mediaOperationService.deleteMedia(any())).thenReturn(coverImage);

        Optional<AccessibleMediaDto> result = projectMediaService.removeCoverImageIfPresent(PROJECT_ID, ACCOUNT_ID);

        assertThat(result).contains(coverImage);
        verify(mediaOperationService).deleteMedia(removeMediaVoCaptor.capture());
        assertThat(removeMediaVoCaptor.getValue().getMediaId()).isEqualTo(MEDIA_ID);
        assertThat(removeMediaVoCaptor.getValue().getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_not_remove_anything_when_project_has_no_cover_image() {
        when(mediaRetrieveService.retrieveAccessibleMediaWithRelatedObjectIdAndFileTypeOptional(PROJECT_ID, FileType.PROJECT_COVER_IMAGE)).thenReturn(Optional.empty());

        Optional<AccessibleMediaDto> result = projectMediaService.removeCoverImageIfPresent(PROJECT_ID, ACCOUNT_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(mediaOperationService);
    }

    private ProjectDto buildProject(String projectId) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(projectId);
        return projectDto;
    }

    private AccessibleMediaDto buildMedia(String projectId, String mediaId, FileType fileType) {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setRelatedObjectId(projectId);
        accessibleMediaDto.setMediaId(mediaId);
        accessibleMediaDto.setFileType(fileType);
        return accessibleMediaDto;
    }
}
