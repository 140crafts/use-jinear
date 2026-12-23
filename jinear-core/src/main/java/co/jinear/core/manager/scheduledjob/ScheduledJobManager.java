package co.jinear.core.manager.scheduledjob;

import co.jinear.core.manager.reminder.ReminderProcessManager;
import co.jinear.core.manager.telemetry.InstanceReportSendManager;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.vo.media.RemoveMediaVo;
import co.jinear.core.service.material.MaterialFtsRefreshService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.media.MediaUploadActivityService;
import co.jinear.core.service.project.domain.ProjectDomainCnameOperatorService;
import co.jinear.core.service.mcp.analytics.McpRetentionService;
import co.jinear.core.service.mention.NoteMentionNotifyService;
import co.jinear.core.service.note.NoteFtsRefreshService;
import co.jinear.core.service.oauth.provider.OauthRetentionService;
import co.jinear.core.service.task.TaskFtsRefreshService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduledJobManager {

    private final MediaRetrieveService mediaRetrieveService;
    private final MediaOperationService mediaOperationService;
    private final MediaUploadActivityService mediaUploadActivityService;
    private final ProjectDomainCnameOperatorService projectDomainCnameOperatorService;
    private final MaterialRetrieveService materialRetrieveService;
    private final ReminderProcessManager reminderProcessManager;
    private final TaskFtsRefreshService taskFtsRefreshService;
    private final NoteFtsRefreshService noteFtsRefreshService;
    private final MaterialFtsRefreshService materialFtsRefreshService;
    private final McpRetentionService mcpRetentionService;
    private final OauthRetentionService oauthRetentionService;
    private final InstanceReportSendManager instanceReportSendManager;
    private final NoteMentionNotifyService noteMentionNotifyService;

    @Async
    @Scheduled(fixedRate = 1440, initialDelay = 10, timeUnit = TimeUnit.MINUTES)
    public void sendInstanceReport() {
        log.info("Send instance report has started.");
        try {
            instanceReportSendManager.sendReport();
        } catch (Exception exception) {
            log.warn("Send instance report has failed. reason: {}", exception.getMessage());
        }
    }

    @Async
    @Scheduled(fixedRate = 6, timeUnit = TimeUnit.HOURS)
    public void rollUpAndPruneMcpUsage() {
        log.info("Roll up and prune mcp usage has started.");
        try {
            mcpRetentionService.rollUpYesterday();
            mcpRetentionService.pruneExpired();
        } catch (Exception exception) {
            log.error("Roll up and prune mcp usage has failed.", exception);
        }
    }

    @Async
    @Scheduled(fixedRate = 6, timeUnit = TimeUnit.HOURS)
    public void pruneExpiredOauthRecords() {
        log.info("Prune expired oauth records has started.");
        try {
            oauthRetentionService.pruneExpired();
        } catch (Exception exception) {
            log.error("Prune expired oauth records has failed.", exception);
        }
    }

    @Async
    @Scheduled(fixedRate = 10, timeUnit = TimeUnit.MINUTES)
    public void updateAllTemporaryPublicMedia() {
        log.info("Update all temporary public media has started.");
        List<String> expiredMedias = mediaRetrieveService.retrieveAllTemporaryPublicAndExpired();
        expiredMedias.forEach(this::updateMediaAsPrivate);
    }

    //    @Async
//    @Scheduled(fixedRate = 5, timeUnit = TimeUnit.MINUTES)
    public void checkAndSyncCustomDomains() {
        log.info("Check and sync custom domains has started.");
        try {
            projectDomainCnameOperatorService.reCheckFailedDomains();
        } catch (Exception e) {
            log.error("Check and sync custom domains has failed.", e);
        }
    }

    @Async
    @Scheduled(fixedRate = 15, timeUnit = TimeUnit.MINUTES)
    public void checkAndUpdateWaitingForUploadMedia() {
        log.info("Retrieve waiting for upload media has started.");
        Page<Media> mediaPage = mediaRetrieveService.retrieveWaitingForUploadMedia();
        log.info("Waiting for upload medias retrieved. Total waiting: {}, Currently processing size: {}", mediaPage.getTotalElements(), mediaPage.getSize());
        mediaPage.forEach(media -> {
            try {
                mediaOperationService.checkExistenceAndUpdateStatus(media.getMediaId())
                        .ifPresent(mediaUploadActivityService::initializeUploadCompletedActivityOfOwner);
            } catch (Exception e) {
                log.error("Check existence and update status has failed.", e);
            }
        });
    }

    @Async
    @Scheduled(fixedRate = 15, timeUnit = TimeUnit.MINUTES)
    public void retrieveDeletedMaterialWithMediaPendingForDeletionAndDeleteTheirMedia() {
        log.info("Retrieve deleted material with media pending for deletion and delete their media has started.");
        Page<Material> materials = materialRetrieveService.retrieveDeletedMaterialWithMediaPendingForDeletion(0);
        if (materials.hasContent()) {
            log.info("Found materials to delete. total: {}, processing: {}", materials.getTotalElements(), materials.getSize());
            materials.forEach(material -> {
                RemoveMediaVo removeMediaVo = new RemoveMediaVo();
                removeMediaVo.setMediaId(material.getMediaId());
                removeMediaVo.setExistingPassiveId(material.getPassiveId());
                mediaOperationService.deleteMedia(removeMediaVo);
            });
        }
    }

    @Async
    @Scheduled(fixedRate = 3, timeUnit = TimeUnit.MINUTES)
    public void processUpcomingReminders() {
        log.info("Process upcoming reminders has started.");
        reminderProcessManager.remindUpcomingJobs();
    }

    @Async
    @Scheduled(fixedRate = 15, timeUnit = TimeUnit.SECONDS)
    public void notifyPendingNoteMentions() {
        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();
    }

    @Async
    @Scheduled(fixedRate = 8, timeUnit = TimeUnit.SECONDS)
    public void refreshTaskFtsMaterializedView() {
        taskFtsRefreshService.refreshIfDirty();
    }

    @Async
    @Scheduled(fixedRate = 8, initialDelay = 4, timeUnit = TimeUnit.SECONDS)
    public void refreshNoteFtsMaterializedView() {
        noteFtsRefreshService.refreshIfDirty();
    }

    @Async
    @Scheduled(fixedRate = 8, initialDelay = 2, timeUnit = TimeUnit.SECONDS)
    public void refreshMaterialFtsMaterializedView() {
        materialFtsRefreshService.refreshIfDirty();
    }

    private void updateMediaAsPrivate(String mediaId) {
        try {
            log.info("Update media as private has started for mediaId: {}", mediaId);
            mediaOperationService.updateMediaAsPrivate(mediaId);
        } catch (Exception e) {
            log.error("[SCHEDULED-MANAGER] Update media as private has failed.", e);
        }
    }
}
