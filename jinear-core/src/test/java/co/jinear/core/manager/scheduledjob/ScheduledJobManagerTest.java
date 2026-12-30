package co.jinear.core.manager.scheduledjob;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.manager.reminder.ReminderProcessManager;
import co.jinear.core.manager.telemetry.InstanceReportSendManager;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.service.material.MaterialFtsRefreshService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.mcp.analytics.McpRetentionService;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.media.MediaUploadActivityService;
import co.jinear.core.service.mention.NoteMentionNotifyService;
import co.jinear.core.service.note.NoteFtsRefreshService;
import co.jinear.core.service.oauth.provider.OauthRetentionService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.service.task.taskreachout.PendingTaskNotificationSendService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ScheduledJobManagerTest extends BaseTest {

    private static final String FIRST_MEDIA_ID = "first-media-id";
    private static final String SECOND_MEDIA_ID = "second-media-id";
    private static final String MATERIAL_MEDIA_ID = "material-media-id";
    private static final String MATERIAL_PASSIVE_ID = "material-passive-id";

    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private MediaOperationService mediaOperationService;
    @Mock
    private MediaUploadActivityService mediaUploadActivityService;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private ReminderProcessManager reminderProcessManager;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private NoteFtsRefreshService noteFtsRefreshService;
    @Mock
    private MaterialFtsRefreshService materialFtsRefreshService;
    @Mock
    private McpRetentionService mcpRetentionService;
    @Mock
    private OauthRetentionService oauthRetentionService;
    @Mock
    private InstanceReportSendManager instanceReportSendManager;
    @Mock
    private NoteMentionNotifyService noteMentionNotifyService;
    @Mock
    private PendingTaskNotificationSendService pendingTaskNotificationSendService;

    private ScheduledJobManager scheduledJobManager;

    @BeforeEach
    void setUp() {
        scheduledJobManager = new ScheduledJobManager(
                mediaRetrieveService,
                mediaOperationService,
                mediaUploadActivityService,
                materialRetrieveService,
                reminderProcessManager,
                taskFtsRefreshService,
                noteFtsRefreshService,
                materialFtsRefreshService,
                mcpRetentionService,
                oauthRetentionService,
                instanceReportSendManager,
                noteMentionNotifyService,
                pendingTaskNotificationSendService
        );
    }

    @Test
    void should_notify_pending_note_mentions() {
        scheduledJobManager.notifyPendingNoteMentions();

        verify(noteMentionNotifyService).notifyPendingMentionsOfNotesNotBeingEdited();
    }

    @Test
    void should_send_pending_task_notifications() {
        scheduledJobManager.sendPendingTaskNotifications();

        verify(pendingTaskNotificationSendService).sendPendingNotificationsOfTasksNotBeingChanged();
    }

    @Test
    void should_send_instance_report() {
        scheduledJobManager.sendInstanceReport();

        verify(instanceReportSendManager).sendReport();
    }

    @Test
    void should_swallow_the_failure_when_instance_report_fails() {
        doThrow(new IllegalStateException("report endpoint is down")).when(instanceReportSendManager).sendReport();

        scheduledJobManager.sendInstanceReport();

        verify(instanceReportSendManager).sendReport();
    }

    @Test
    void should_roll_up_before_pruning_mcp_usage() {
        scheduledJobManager.rollUpAndPruneMcpUsage();

        InOrder inOrder = Mockito.inOrder(mcpRetentionService);
        inOrder.verify(mcpRetentionService).rollUpYesterday();
        inOrder.verify(mcpRetentionService).pruneExpired();
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_prune_mcp_usage_when_roll_up_fails() {
        doThrow(new IllegalStateException("roll up failed")).when(mcpRetentionService).rollUpYesterday();

        scheduledJobManager.rollUpAndPruneMcpUsage();

        verify(mcpRetentionService, never()).pruneExpired();
    }

    @Test
    void should_prune_expired_oauth_records() {
        scheduledJobManager.pruneExpiredOauthRecords();

        verify(oauthRetentionService).pruneExpired();
    }

    @Test
    void should_swallow_the_failure_when_oauth_prune_fails() {
        doThrow(new IllegalStateException("prune failed")).when(oauthRetentionService).pruneExpired();

        scheduledJobManager.pruneExpiredOauthRecords();

        verify(oauthRetentionService).pruneExpired();
    }

    @Test
    void should_update_every_expired_temporary_public_media_as_private() {
        List<String> expiredMediaIds = List.of(FIRST_MEDIA_ID, SECOND_MEDIA_ID);
        when(mediaRetrieveService.retrieveAllTemporaryPublicAndExpired()).thenReturn(expiredMediaIds);

        scheduledJobManager.updateAllTemporaryPublicMedia();

        verify(mediaOperationService).updateMediaAsPrivate(FIRST_MEDIA_ID);
        verify(mediaOperationService).updateMediaAsPrivate(SECOND_MEDIA_ID);
    }

    @Test
    void should_continue_with_next_media_when_one_media_update_fails() {
        List<String> expiredMediaIds = List.of(FIRST_MEDIA_ID, SECOND_MEDIA_ID);
        when(mediaRetrieveService.retrieveAllTemporaryPublicAndExpired()).thenReturn(expiredMediaIds);
        doThrow(new IllegalStateException("storage failure")).when(mediaOperationService).updateMediaAsPrivate(FIRST_MEDIA_ID);

        scheduledJobManager.updateAllTemporaryPublicMedia();

        verify(mediaOperationService).updateMediaAsPrivate(SECOND_MEDIA_ID);
    }

    @Test
    void should_do_nothing_when_no_temporary_public_media_expired() {
        when(mediaRetrieveService.retrieveAllTemporaryPublicAndExpired()).thenReturn(List.of());

        scheduledJobManager.updateAllTemporaryPublicMedia();

        verifyNoInteractions(mediaOperationService);
    }

    @Test
    void should_initialize_activity_only_for_waiting_media_whose_upload_is_completed_by_the_check() {
        AccessibleMediaDto completedMedia = new AccessibleMediaDto();
        givenWaitingMedia(FIRST_MEDIA_ID, SECOND_MEDIA_ID);
        when(mediaOperationService.checkExistenceAndUpdateStatus(FIRST_MEDIA_ID)).thenReturn(Optional.of(completedMedia));
        when(mediaOperationService.checkExistenceAndUpdateStatus(SECOND_MEDIA_ID)).thenReturn(Optional.empty());

        scheduledJobManager.checkAndUpdateWaitingForUploadMedia();

        verify(mediaOperationService).checkExistenceAndUpdateStatus(SECOND_MEDIA_ID);
        verify(mediaUploadActivityService).initializeUploadCompletedActivityOfOwner(completedMedia);
        verifyNoMoreInteractions(mediaUploadActivityService);
    }

    @Test
    void should_continue_with_next_waiting_media_when_one_check_fails() {
        givenWaitingMedia(FIRST_MEDIA_ID, SECOND_MEDIA_ID);
        doThrow(new IllegalStateException("storage failure")).when(mediaOperationService).checkExistenceAndUpdateStatus(FIRST_MEDIA_ID);

        scheduledJobManager.checkAndUpdateWaitingForUploadMedia();

        verify(mediaOperationService).checkExistenceAndUpdateStatus(SECOND_MEDIA_ID);
    }

    @Test
    void should_delete_media_of_deleted_materials() {
        Material material = new Material();
        material.setMediaId(MATERIAL_MEDIA_ID);
        material.setPassiveId(MATERIAL_PASSIVE_ID);
        Page<Material> materialPage = new PageImpl<>(List.of(material));
        when(materialRetrieveService.retrieveDeletedMaterialWithMediaPendingForDeletion(0)).thenReturn(materialPage);

        scheduledJobManager.retrieveDeletedMaterialWithMediaPendingForDeletionAndDeleteTheirMedia();

        ArgumentCaptor<RemoveMediaVo> removeMediaVoCaptor = ArgumentCaptor.forClass(RemoveMediaVo.class);
        verify(mediaOperationService).deleteMedia(removeMediaVoCaptor.capture());
        RemoveMediaVo removeMediaVo = removeMediaVoCaptor.getValue();
        assertThat(removeMediaVo.getMediaId()).isEqualTo(MATERIAL_MEDIA_ID);
        assertThat(removeMediaVo.getExistingPassiveId()).isEqualTo(MATERIAL_PASSIVE_ID);
    }

    @Test
    void should_not_delete_any_media_when_no_deleted_material_is_pending() {
        Page<Material> emptyPage = new PageImpl<>(List.of());
        when(materialRetrieveService.retrieveDeletedMaterialWithMediaPendingForDeletion(0)).thenReturn(emptyPage);

        scheduledJobManager.retrieveDeletedMaterialWithMediaPendingForDeletionAndDeleteTheirMedia();

        verify(mediaOperationService, never()).deleteMedia(any(RemoveMediaVo.class));
    }

    @Test
    void should_process_upcoming_reminders() {
        scheduledJobManager.processUpcomingReminders();

        verify(reminderProcessManager).remindUpcomingJobs();
    }

    @Test
    void should_refresh_task_fts_materialized_view() {
        scheduledJobManager.refreshTaskFtsMaterializedView();

        verify(taskFtsRefreshService).refreshIfDirty();
    }

    @Test
    void should_refresh_note_fts_materialized_view() {
        scheduledJobManager.refreshNoteFtsMaterializedView();

        verify(noteFtsRefreshService).refreshIfDirty();
    }

    @Test
    void should_refresh_material_fts_materialized_view() {
        scheduledJobManager.refreshMaterialFtsMaterializedView();

        verify(materialFtsRefreshService).refreshIfDirty();
    }

    private void givenWaitingMedia(String... mediaIds) {
        List<Media> waitingMedia = Stream.of(mediaIds)
                .map(this::mediaWithId)
                .toList();
        when(mediaRetrieveService.retrieveWaitingForUploadMedia()).thenReturn(new PageImpl<>(waitingMedia));
    }

    private Media mediaWithId(String mediaId) {
        Media media = new Media();
        media.setMediaId(mediaId);
        return media;
    }
}
