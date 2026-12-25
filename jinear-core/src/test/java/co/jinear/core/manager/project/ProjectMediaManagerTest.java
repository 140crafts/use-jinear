package co.jinear.core.manager.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMediaManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String PROJECT_ID = "project-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private MediaValidator mediaValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectMediaService projectMediaService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private ProjectActivityService projectActivityService;
    @Mock
    private MultipartFile file;

    private ProjectMediaManager projectMediaManager;

    @BeforeEach
    void setUp() {
        projectMediaManager = new ProjectMediaManager(
                sessionInfoService,
                projectAccessValidator,
                mediaValidator,
                projectRetrieveService,
                projectMediaService,
                mediaRetrieveService,
                projectActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
    }

    @Test
    void should_change_profile_picture_and_initialize_activity_with_old_and_new_picture() {
        ProjectDto projectDto = new ProjectDto();
        AccessibleMediaDto oldPicture = new AccessibleMediaDto();
        AccessibleMediaDto newPicture = new AccessibleMediaDto();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(PROJECT_ID)).thenReturn(Optional.of(oldPicture));
        when(projectMediaService.changeProfilePicture(PROJECT_ID, ACCOUNT_ID, file)).thenReturn(newPicture);

        BaseResponse response = projectMediaManager.changeProjectProfilePicture(PROJECT_ID, file);

        assertThat(response).isNotNull();
        verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        verify(mediaValidator).validateForSafeImage(file);
        verify(projectActivityService).initializeProjectProfilePictureChangedActivity(ACCOUNT_ID, SESSION_ID, projectDto, oldPicture, newPicture);
    }

    @Test
    void should_throw_exception_when_changing_profile_picture_without_project_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectMediaManager.changeProjectProfilePicture(PROJECT_ID, file))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(mediaValidator, projectMediaService, projectActivityService);
    }

    @Test
    void should_throw_exception_when_profile_picture_is_not_safe() {
        doThrow(new BusinessException("media.explicit.content")).when(mediaValidator).validateForSafeImage(file);

        assertThatThrownBy(() -> projectMediaManager.changeProjectProfilePicture(PROJECT_ID, file))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMediaService, projectActivityService);
    }

    @Test
    void should_remove_profile_picture_and_initialize_activity_without_new_picture() {
        ProjectDto projectDto = new ProjectDto();
        AccessibleMediaDto removedPicture = new AccessibleMediaDto();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(projectMediaService.removeProfilePictureIfPresent(PROJECT_ID, ACCOUNT_ID)).thenReturn(Optional.of(removedPicture));

        projectMediaManager.removeProjectProfilePicture(PROJECT_ID);

        verify(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);
        verify(projectActivityService).initializeProjectProfilePictureChangedActivity(ACCOUNT_ID, SESSION_ID, projectDto, removedPicture, null);
    }

    @Test
    void should_throw_exception_when_removing_profile_picture_without_project_admin_access() {
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> projectMediaManager.removeProjectProfilePicture(PROJECT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(projectMediaService, projectActivityService);
    }
}
