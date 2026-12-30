package co.jinear.core.repository;

import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.vo.task.TaskMediaVo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskMediaRepository extends JpaRepository<Media, String> {

    @Query("""
                select coalesce(
                (select sum(media.size)
                 from Task task, Media media
                 where media.relatedObjectId = task.taskId 
                   and task.workspaceId = :workspaceId 
                   and task.passiveId is null
                   and media.uploadStatus = 1  
                   and media.passiveId is null), 0)
            +
            coalesce(
                (select sum(media.size)
                 from Material material, Media media
                 where media.mediaId = material.mediaId 
                   and material.workspaceId = :workspaceId 
                   and material.passiveId is null
                   and media.uploadStatus = 1 
                   and media.passiveId is null), 0)
            +
            coalesce(
                (select sum(media.size)
                 from Media media
                 where media.ownerId = :workspaceId
                   and media.fileType = co.jinear.core.model.enumtype.media.FileType.RICH_TEXT_IMAGE
                   and media.visibility = 1
                   and media.passiveId is null), 0)
            """)
    Long sumAllMediaSizeForWorkspace(@Param("workspaceId") String workspaceId);

    @Query("""
            select new co.jinear.core.model.vo.task.TaskMediaVo(task,media)
            from Task task, Media media
            where
             media.relatedObjectId = task.taskId and
             task.workspaceId = :workspaceId and
             task.projectId = :projectId and
             task.passiveId is null and
             media.passiveId is null and
             media.uploadStatus = :uploadStatus
             order by media.createdDate
            """)
    Page<TaskMediaVo> retrieveAllFromWorkspaceAndProject(@Param("workspaceId") String workspaceId,
                                                         @Param("projectId") String projectId,
                                                         @Param("uploadStatus") MediaFileUploadStatusType uploadStatus,
                                                         Pageable pageable);

    @Query("""
            select new co.jinear.core.model.vo.task.TaskMediaVo(task,media)
            from Task task, Media media
            where
             media.relatedObjectId = task.taskId and
             task.workspaceId = :workspaceId and
             task.projectId = :projectId and
             task.passiveId is null and
             media.passiveId is null and
             media.uploadStatus = :uploadStatus and
             (task.ownerId = :requestingAccountId or task.assignedTo = :requestingAccountId)
             order by media.createdDate
            """)
    Page<TaskMediaVo> retrieveAllFromWorkspaceAndProjectAndOwnerOrAssignee(@Param("workspaceId") String workspaceId,
                                                                           @Param("projectId") String projectId,
                                                                           @Param("requestingAccountId") String requestingAccountId,
                                                                           @Param("uploadStatus") MediaFileUploadStatusType uploadStatus,
                                                                           Pageable pageable);
}
