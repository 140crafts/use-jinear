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
        when(mediaOperationService.changeProfilePicture(any())).thenReturn(profilePicture);

        AccessibleMediaDto result = projectMediaService.changeProfilePicture(PROJECT_ID, ACCOUNT_ID, file);

        assertThat(result).isSameAs(profilePicture);
        verify(mediaOperationService).changeProfilePicture(initializeMediaVoCaptor.capture());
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
        AccessibleMediaDto profilePicture = buildPicture(PROJECT_ID, MEDIA_ID);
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
    void should_fill_newest_profile_picture_of_each_project_with_one_query() {
        ProjectDto projectWithPicture = buildProject(PROJECT_ID);
        ProjectDto projectWithoutPicture = buildProject(OTHER_PROJECT_ID);
        AccessibleMediaDto olderPicture = buildPicture(PROJECT_ID, "media-0");
        AccessibleMediaDto newerPicture = buildPicture(PROJECT_ID, MEDIA_ID);
        when(mediaRetrieveService.retrieveAllByRelatedObjectIds(List.of(PROJECT_ID, OTHER_PROJECT_ID), List.of(FileType.PROFILE_PIC))).thenReturn(List.of(olderPicture, newerPicture));

        projectMediaService.fillProfilePictures(List.of(projectWithPicture, projectWithoutPicture));

        assertThat(projectWithPicture.getProfilePicture()).isSameAs(newerPicture);
        assertThat(projectWithoutPicture.getProfilePicture()).isNull();
    }

    private ProjectDto buildProject(String projectId) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(projectId);
        return projectDto;
    }

    private AccessibleMediaDto buildPicture(String projectId, String mediaId) {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setRelatedObjectId(projectId);
        accessibleMediaDto.setMediaId(mediaId);
        return accessibleMediaDto;
    }
}
