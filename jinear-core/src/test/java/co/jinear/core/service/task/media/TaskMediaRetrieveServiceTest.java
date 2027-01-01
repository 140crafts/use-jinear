package co.jinear.core.service.task.media;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskMediaDtoConverter;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.task.TaskMediaDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.vo.task.TaskMediaVo;
import co.jinear.core.repository.TaskMediaRepository;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskMediaRetrieveServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TASK_ID = "task-1";
    private static final String MEDIA_ID = "media-1";
    private static final int PAGE_SIZE = 250;

    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private TaskMediaRepository taskMediaRepository;
    @Mock
    private TaskMediaDtoConverter taskMediaDtoConverter;

    private TaskMediaRetrieveService taskMediaRetrieveService;

    @BeforeEach
    void setUp() {
        taskMediaRetrieveService = new TaskMediaRetrieveService(mediaRetrieveService, taskMediaRepository, taskMediaDtoConverter);
    }

    @Test
    void should_retrieve_media_of_task() {
        MediaDto mediaDto = new MediaDto();
        when(mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(mediaDto);

        MediaDto result = taskMediaRetrieveService.retrieve(TASK_ID, MEDIA_ID);

        assertThat(result).isSameAs(mediaDto);
    }

    @Test
    void should_retrieve_media_of_task_including_deleted() {
        MediaDto mediaDto = new MediaDto();
        when(mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectIdIncludingPassive(MEDIA_ID, TASK_ID)).thenReturn(mediaDto);

        MediaDto result = taskMediaRetrieveService.retrieveInclDeleted(TASK_ID, MEDIA_ID);

        assertThat(result).isSameAs(mediaDto);
    }

    @Test
    void should_retrieve_all_media_of_workspace_and_project_as_page_of_250() {
        TaskMediaVo taskMediaVo = new TaskMediaVo();
        TaskMediaDto taskMediaDto = new TaskMediaDto();
        when(taskMediaRepository.retrieveAllFromWorkspaceAndProject(WORKSPACE_ID, PROJECT_ID, MediaFileUploadStatusType.COMPLETED, PageRequest.of(1, PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskMediaVo)));
        when(taskMediaDtoConverter.convert(taskMediaVo)).thenReturn(taskMediaDto);

        PageDto<TaskMediaDto> result = taskMediaRetrieveService.retrieveAllFromWorkspaceAndProject(WORKSPACE_ID, PROJECT_ID, MediaFileUploadStatusType.COMPLETED, 1);

        assertThat(result.getContent()).containsExactly(taskMediaDto);
    }

    @Test
    void should_retrieve_media_of_workspace_and_project_for_owner_or_assignee_as_page_of_250() {
        TaskMediaVo taskMediaVo = new TaskMediaVo();
        TaskMediaDto taskMediaDto = new TaskMediaDto();
        when(taskMediaRepository.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(WORKSPACE_ID, PROJECT_ID, "account-1", MediaFileUploadStatusType.COMPLETED, PageRequest.of(0, PAGE_SIZE))).thenReturn(new PageImpl<>(List.of(taskMediaVo)));
        when(taskMediaDtoConverter.convert(taskMediaVo)).thenReturn(taskMediaDto);

        PageDto<TaskMediaDto> result = taskMediaRetrieveService.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(WORKSPACE_ID, PROJECT_ID, "account-1", MediaFileUploadStatusType.COMPLETED, 0);

        assertThat(result.getContent()).containsExactly(taskMediaDto);
    }

    @Test
    void should_retrieve_accessible_media_with_upload_status() {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaRetrieveService.retrieveAccessibleMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, TASK_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(accessibleMediaDto);

        AccessibleMediaDto result = taskMediaRetrieveService.retrieveAccessible(TASK_ID, MEDIA_ID, MediaFileUploadStatusType.COMPLETED);

        assertThat(result).isSameAs(accessibleMediaDto);
    }

    @Test
    void should_retrieve_task_file_media_related_with_task() {
        MediaDto mediaDto = new MediaDto();
        when(mediaRetrieveService.retrieveAllByRelatedObject(TASK_ID, FileType.TASK_FILE)).thenReturn(List.of(mediaDto));

        List<MediaDto> result = taskMediaRetrieveService.retrieveTaskRelatedMedia(TASK_ID);

        assertThat(result).containsExactly(mediaDto);
    }

    @Test
    void should_return_presigned_link_as_string_when_retrieving_public_download_link() throws MalformedURLException {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        URL url = URI.create("https://storage.test/signed").toURL();
        when(mediaRetrieveService.retrievePresignedPublicDownloadLink(accessibleMediaDto)).thenReturn(url);

        String result = taskMediaRetrieveService.retrievePublicDownloadLink(accessibleMediaDto);

        assertThat(result).isEqualTo("https://storage.test/signed");
    }

    @Test
    void should_return_link_that_saves_file_as_string() throws MalformedURLException {
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        URL url = URI.create("https://storage.test/signed-attachment").toURL();
        when(mediaRetrieveService.retrievePresignedDownloadLinkThatSavesFile(accessibleMediaDto)).thenReturn(url);

        String result = taskMediaRetrieveService.retrieveDownloadLinkThatSavesFile(accessibleMediaDto);

        assertThat(result).isEqualTo("https://storage.test/signed-attachment");
    }
}
