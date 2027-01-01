package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.media.MediaDto;
import co.jinear.core.model.dto.media.WaitingMediaResultDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskMediaDto;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.request.media.MediaUploadUrlRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.media.MediaUploadUrlResponse;
import co.jinear.core.model.response.task.TaskMediaResponse;
import co.jinear.core.model.response.task.TaskMediaUploadResponse;
import co.jinear.core.model.response.task.TaskPaginatedMediaResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.media.TaskMediaOperationService;
import co.jinear.core.service.task.media.TaskMediaRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceMediaLimitQueryService;
import co.jinear.core.validator.workspace.WorkspaceTierValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.List;

import static co.jinear.core.task.HiddenRelatedTaskFixture.PROJECT_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.VIEWER;
import static co.jinear.core.task.HiddenRelatedTaskFixture.WORKSPACE_ID;
import static co.jinear.core.task.HiddenRelatedTaskFixture.assertTheSubtaskOfSomeoneElseIsMasked;
import static co.jinear.core.task.HiddenRelatedTaskFixture.maskServiceThatRetrievesMembershipsFrom;
import static co.jinear.core.task.HiddenRelatedTaskFixture.taskOfViewerWithASubtaskOfSomeoneElse;
import static co.jinear.core.task.HiddenRelatedTaskFixture.viewerSeesOnlyTheirOwnTasksInTheProject;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskMediaManagerTest extends BaseTest {

    private static final String SESSION_ID = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String MEDIA_ID = "media-1";

    @Mock
    private TaskMediaOperationService taskMediaOperationService;
    @Mock
    private TaskMediaRetrieveService taskMediaRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private WorkspaceTierValidator workspaceTierValidator;
    @Mock
    private WorkspaceMediaLimitQueryService workspaceMediaLimitQueryService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private TaskMediaManager taskMediaManager;

    @BeforeEach
    void setUp() {
        taskMediaManager = new TaskMediaManager(
                taskMediaOperationService,
                taskMediaRetrieveService,
                sessionInfoService,
                taskRetrieveService,
                taskAccessValidator,
                workspaceTierValidator,
                workspaceMediaLimitQueryService,
                taskActivityService,
                projectAccessValidator,
                projectRetrieveService,
                taskFtsRefreshService,
                mediaRetrieveService,
                maskServiceThatRetrievesMembershipsFrom(projectMemberRetrieveService)
        );
        when(sessionInfoService.currentAccountId()).thenReturn(VIEWER);
    }

    @Test
    void should_list_task_media_after_task_access_is_validated() {
        TaskDto taskDto = taskWithWorkspace();
        MediaDto mediaDto = new MediaDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaRetrieveService.retrieveTaskRelatedMedia(TASK_ID)).thenReturn(List.of(mediaDto));

        TaskMediaResponse response = taskMediaManager.retrieveTaskMediaList(TASK_ID);

        assertThat(response.getData()).containsExactly(mediaDto);
        InOrder inOrder = Mockito.inOrder(taskRetrieveService, taskAccessValidator, taskMediaRetrieveService);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);
        inOrder.verify(taskMediaRetrieveService).retrieveTaskRelatedMedia(TASK_ID);
    }

    @Test
    void should_throw_exception_when_listing_task_media_without_task_access() {
        TaskDto taskDto = taskWithWorkspace();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);

        assertThatThrownBy(() -> taskMediaManager.retrieveTaskMediaList(TASK_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaRetrieveService);
    }

    @Test
    void should_mask_related_tasks_hidden_from_viewer_in_media_of_project() {
        ProjectDto project = project(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        TaskMediaDto mediaOfTask = new TaskMediaDto();
        mediaOfTask.setTask(taskOfViewerWithASubtaskOfSomeoneElse());
        PageDto<TaskMediaDto> mediaPage = new PageDto<>(new PageImpl<>(List.of(mediaOfTask)));
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project);
        when(taskMediaRetrieveService.retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(WORKSPACE_ID, PROJECT_ID, VIEWER, MediaFileUploadStatusType.COMPLETED, 0)).thenReturn(mediaPage);
        viewerSeesOnlyTheirOwnTasksInTheProject(projectMemberRetrieveService);

        TaskPaginatedMediaResponse response = taskMediaManager.retrieveTaskMediaListFromProject(PROJECT_ID, 0);

        assertTheSubtaskOfSomeoneElseIsMasked(response.getData().getContent().getFirst().getTask());
        Mockito.verify(projectAccessValidator).validateProjectAccess(VIEWER, project);
    }

    @Test
    void should_list_all_media_of_project_when_tasks_are_visible_to_all_project_members() {
        ProjectDto project = project(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        TaskMediaDto mediaOfTask = new TaskMediaDto();
        PageDto<TaskMediaDto> mediaPage = new PageDto<>(new PageImpl<>(List.of(mediaOfTask)));
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project);
        when(taskMediaRetrieveService.retrieveAllFromWorkspaceAndProject(WORKSPACE_ID, PROJECT_ID, MediaFileUploadStatusType.COMPLETED, 3)).thenReturn(mediaPage);

        TaskPaginatedMediaResponse response = taskMediaManager.retrieveTaskMediaListFromProject(PROJECT_ID, 3);

        assertThat(response.getData().getContent()).containsExactly(mediaOfTask);
        Mockito.verify(taskMediaRetrieveService, Mockito.never()).retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyInt());
    }

    @Test
    void should_throw_exception_when_listing_media_of_project_without_project_access() {
        ProjectDto project = project(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(VIEWER, project);

        assertThatThrownBy(() -> taskMediaManager.retrieveTaskMediaListFromProject(PROJECT_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaRetrieveService);
    }

    @Test
    void should_upload_media_and_write_activity_and_mark_search_index_dirty() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MockMultipartFile file = new MockMultipartFile("file", "spec.pdf", "application/pdf", new byte[]{1, 2, 3});
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setMediaId(MEDIA_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaOperationService.upload(VIEWER, taskDto, file)).thenReturn(accessibleMediaDto);

        TaskMediaUploadResponse response = taskMediaManager.uploadTaskMedia(TASK_ID, file);

        assertThat(response.getMediaId()).isEqualTo(MEDIA_ID);
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, workspaceTierValidator, workspaceMediaLimitQueryService, taskMediaOperationService, taskActivityService, taskFtsRefreshService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);
        inOrder.verify(workspaceTierValidator).validateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
        inOrder.verify(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 3L, WorkspaceTier.PRO);
        inOrder.verify(taskMediaOperationService).upload(VIEWER, taskDto, file);
        inOrder.verify(taskActivityService).initializeTaskAttachmentAddedActivity(VIEWER, SESSION_ID, taskDto, MEDIA_ID);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_throw_exception_when_uploading_media_to_workspace_that_is_not_pro() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MockMultipartFile file = new MockMultipartFile("file", "spec.pdf", "application/pdf", new byte[]{1});
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new BusinessException()).when(workspaceTierValidator).validateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);

        assertThatThrownBy(() -> taskMediaManager.uploadTaskMedia(TASK_ID, file))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskMediaOperationService, taskActivityService, taskFtsRefreshService);
    }

    @Test
    void should_throw_exception_when_uploading_media_over_storage_limit() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MockMultipartFile file = new MockMultipartFile("file", "spec.pdf", "application/pdf", new byte[]{1});
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new BusinessException()).when(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 1L, WorkspaceTier.PRO);

        assertThatThrownBy(() -> taskMediaManager.uploadTaskMedia(TASK_ID, file))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskMediaOperationService, taskActivityService, taskFtsRefreshService);
    }

    @Test
    void should_delete_media_write_activity_and_mark_search_index_dirty() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaOperationService.delete(VIEWER, MEDIA_ID, TASK_ID)).thenReturn(accessibleMediaDto);

        BaseResponse response = taskMediaManager.deleteTaskMedia(TASK_ID, MEDIA_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, taskMediaOperationService, taskActivityService, taskFtsRefreshService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);
        inOrder.verify(taskMediaOperationService).delete(VIEWER, MEDIA_ID, TASK_ID);
        inOrder.verify(taskActivityService).initializeTaskAttachmentDeletedActivity(VIEWER, SESSION_ID, taskDto, accessibleMediaDto);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_throw_exception_when_deleting_media_without_task_access() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);

        assertThatThrownBy(() -> taskMediaManager.deleteTaskMedia(TASK_ID, MEDIA_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaOperationService, taskActivityService, taskFtsRefreshService);
    }

    @Test
    void should_redirect_to_signed_link_when_downloading_private_media() throws IOException {
        TaskDto taskDto = taskWithWorkspace();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setVisibility(MediaVisibilityType.PRIVATE);
        accessibleMediaDto.setOriginalName("spec.pdf");
        accessibleMediaDto.setUrl("https://storage.test/private");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaRetrieveService.retrieveAccessible(TASK_ID, MEDIA_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(accessibleMediaDto);
        when(taskMediaRetrieveService.retrievePublicDownloadLink(accessibleMediaDto)).thenReturn("https://storage.test/signed");

        taskMediaManager.downloadTaskMedia(response, TASK_ID, MEDIA_ID, false);

        assertThat(response.getRedirectedUrl()).isEqualTo("https://storage.test/signed");
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("attachment; filename=\"spec.pdf\"");
    }

    @Test
    void should_redirect_to_media_url_when_downloading_public_media() throws IOException {
        TaskDto taskDto = taskWithWorkspace();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setVisibility(MediaVisibilityType.PUBLIC);
        accessibleMediaDto.setOriginalName("design.png");
        accessibleMediaDto.setUrl("https://storage.test/public");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaRetrieveService.retrieveAccessible(TASK_ID, MEDIA_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(accessibleMediaDto);

        taskMediaManager.downloadTaskMedia(response, TASK_ID, MEDIA_ID, false);

        assertThat(response.getRedirectedUrl()).isEqualTo("https://storage.test/public");
        Mockito.verify(taskMediaRetrieveService, Mockito.never()).retrievePublicDownloadLink(Mockito.any());
    }

    @ParameterizedTest
    @EnumSource(value = MediaVisibilityType.class, names = {"PRIVATE", "PUBLIC"})
    void should_redirect_to_link_that_saves_file_for_every_visibility_when_download_is_requested(MediaVisibilityType visibility) throws IOException {
        TaskDto taskDto = taskWithWorkspace();
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        accessibleMediaDto.setVisibility(visibility);
        accessibleMediaDto.setOriginalName("spec.pdf");
        accessibleMediaDto.setUrl("https://storage.test/plain");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaRetrieveService.retrieveAccessible(TASK_ID, MEDIA_ID, MediaFileUploadStatusType.COMPLETED)).thenReturn(accessibleMediaDto);
        when(taskMediaRetrieveService.retrieveDownloadLinkThatSavesFile(accessibleMediaDto)).thenReturn("https://storage.test/signed-attachment");

        taskMediaManager.downloadTaskMedia(response, TASK_ID, MEDIA_ID, true);

        assertThat(response.getRedirectedUrl()).isEqualTo("https://storage.test/signed-attachment");
    }

    @Test
    void should_throw_exception_when_requesting_file_download_without_task_access() {
        TaskDto taskDto = taskWithWorkspace();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);

        assertThatThrownBy(() -> taskMediaManager.downloadTaskMedia(response, TASK_ID, MEDIA_ID, true))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaRetrieveService);
    }

    @Test
    void should_throw_exception_when_downloading_media_without_task_access() {
        TaskDto taskDto = taskWithWorkspace();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(VIEWER, taskDto);

        assertThatThrownBy(() -> taskMediaManager.downloadTaskMedia(response, TASK_ID, MEDIA_ID, false))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaRetrieveService);
    }

    @Test
    void should_update_visibility_and_initialize_activity_when_media_is_related_with_task() {
        TaskDto taskDto = taskWithWorkspace();
        MediaDto mediaDtoBeforeChange = new MediaDto();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(true);
        when(mediaRetrieveService.retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(mediaDtoBeforeChange);

        BaseResponse response = taskMediaManager.updateTaskMediaVisibility(TASK_ID, MEDIA_ID, MediaVisibilityType.PUBLIC);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(mediaRetrieveService, taskMediaOperationService, taskActivityService);
        inOrder.verify(mediaRetrieveService).retrieveMediaWithMediaIdAndRelatedObjectId(MEDIA_ID, TASK_ID);
        inOrder.verify(taskMediaOperationService).updateMediaVisibility(MEDIA_ID, MediaVisibilityType.PUBLIC);
        inOrder.verify(taskActivityService).initializeTaskAttachmentVisibilityChangedActivity(VIEWER, SESSION_ID, taskDto, mediaDtoBeforeChange, MediaVisibilityType.PUBLIC);
    }

    @Test
    void should_throw_exception_when_updating_visibility_of_media_of_another_task() {
        TaskDto taskDto = taskWithWorkspace();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskMediaManager.updateTaskMediaVisibility(TASK_ID, MEDIA_ID, MediaVisibilityType.PUBLIC))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaOperationService, taskActivityService);
    }

    @Test
    void should_retrieve_upload_url_after_tier_and_storage_limit_are_validated() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MediaUploadUrlRequest request = uploadUrlRequest();
        WaitingMediaResultDto waitingMediaResultDto = WaitingMediaResultDto.builder().mediaId(MEDIA_ID).presignedUrl("https://storage.test/put").build();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaOperationService.retrieveUploadUrl(Mockito.any(), Mockito.eq(taskDto), Mockito.eq("brief.pdf"), Mockito.eq("application/pdf"), Mockito.eq(1024L))).thenReturn(waitingMediaResultDto);

        MediaUploadUrlResponse response = taskMediaManager.retrieveTaskMediaUploadUrl(TASK_ID, request);

        assertThat(response.getWaitingMediaResultDto()).isSameAs(waitingMediaResultDto);
        Mockito.verify(workspaceTierValidator).validateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
        Mockito.verify(workspaceMediaLimitQueryService).validateWorkspaceStorageLimitNotExceeded(WORKSPACE_ID, 1024L, WorkspaceTier.PRO);
    }

    @Test
    void should_retrieve_upload_url_with_current_account_as_owner_of_media() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MediaUploadUrlRequest request = uploadUrlRequest();
        WaitingMediaResultDto waitingMediaResultDto = WaitingMediaResultDto.builder().mediaId(MEDIA_ID).build();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(taskMediaOperationService.retrieveUploadUrl(VIEWER, taskDto, "brief.pdf", "application/pdf", 1024L)).thenReturn(waitingMediaResultDto);

        MediaUploadUrlResponse response = taskMediaManager.retrieveTaskMediaUploadUrl(TASK_ID, request);

        assertThat(response.getWaitingMediaResultDto()).isSameAs(waitingMediaResultDto);
    }

    @Test
    void should_throw_exception_when_retrieving_upload_url_for_workspace_that_is_not_pro() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MediaUploadUrlRequest request = uploadUrlRequest();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new BusinessException()).when(workspaceTierValidator).validateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);

        assertThatThrownBy(() -> taskMediaManager.retrieveTaskMediaUploadUrl(TASK_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskMediaOperationService);
    }

    @Test
    void should_complete_upload_write_activity_and_mark_search_index_dirty_when_media_is_related_with_task() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(true);
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(true);
        when(taskMediaOperationService.updateTaskMediaAsCompleted(MEDIA_ID)).thenReturn(true);

        BaseResponse response = taskMediaManager.notifyUploadCompleted(TASK_ID, MEDIA_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskMediaOperationService, taskActivityService, taskFtsRefreshService);
        inOrder.verify(taskMediaOperationService).updateTaskMediaAsCompleted(MEDIA_ID);
        inOrder.verify(taskActivityService).initializeTaskAttachmentAddedActivity(VIEWER, SESSION_ID, taskDto, MEDIA_ID);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_not_write_activity_again_when_upload_is_already_completed() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MediaDto completedMedia = new MediaDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(true);
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(true);
        when(taskMediaOperationService.updateTaskMediaAsCompleted(MEDIA_ID)).thenReturn(false);
        when(taskMediaRetrieveService.retrieve(TASK_ID, MEDIA_ID)).thenReturn(completedMedia);

        MediaDto result = taskMediaManager.completeTaskMediaUpload(TASK_ID, MEDIA_ID);

        assertThat(result).isSameAs(completedMedia);
        verifyNoInteractions(taskActivityService);
    }

    @Test
    void should_return_the_completed_media_when_upload_is_completed() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        MediaDto completedMedia = new MediaDto();
        completedMedia.setMediaId(MEDIA_ID);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(true);
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(true);
        when(taskMediaRetrieveService.retrieve(TASK_ID, MEDIA_ID)).thenReturn(completedMedia);

        MediaDto result = taskMediaManager.completeTaskMediaUpload(TASK_ID, MEDIA_ID);

        assertThat(result).isSameAs(completedMedia);
        InOrder inOrder = Mockito.inOrder(taskMediaOperationService, taskMediaRetrieveService);
        inOrder.verify(taskMediaOperationService).updateTaskMediaAsCompleted(MEDIA_ID);
        inOrder.verify(taskMediaRetrieveService).retrieve(TASK_ID, MEDIA_ID);
    }

    @Test
    void should_throw_exception_when_completing_upload_whose_file_is_not_in_storage() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(true);
        when(mediaRetrieveService.checkMediaFileExistsInStorage(MEDIA_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskMediaManager.completeTaskMediaUpload(TASK_ID, MEDIA_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getMessage()).isEqualTo("media.upload.file-not-in-storage"));

        verifyNoInteractions(taskMediaOperationService, taskActivityService, taskFtsRefreshService);
    }

    @Test
    void should_throw_exception_when_completing_upload_of_media_of_another_task() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = taskWithWorkspace();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(mediaRetrieveService.checkMediaRelatedWithRelatedObjectId(MEDIA_ID, TASK_ID)).thenReturn(false);

        assertThatThrownBy(() -> taskMediaManager.notifyUploadCompleted(TASK_ID, MEDIA_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskMediaOperationService, taskActivityService, taskFtsRefreshService);
    }

    private TaskDto taskWithWorkspace() {
        TaskDto taskDto = new TaskDto();
        taskDto.setTaskId(TASK_ID);
        taskDto.setWorkspaceId(WORKSPACE_ID);
        return taskDto;
    }

    private ProjectDto project(ProjectTaskVisibilityType visibility) {
        ProjectDto project = new ProjectDto();
        project.setProjectId(PROJECT_ID);
        project.setWorkspaceId(WORKSPACE_ID);
        project.setTaskVisibility(visibility);
        return project;
    }

    private MediaUploadUrlRequest uploadUrlRequest() {
        MediaUploadUrlRequest request = new MediaUploadUrlRequest();
        request.setOriginalName("brief.pdf");
        request.setFileSize(1024L);
        request.setContentType("application/pdf");
        return request;
    }
}
