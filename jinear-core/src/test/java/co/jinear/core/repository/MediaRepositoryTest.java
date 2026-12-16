package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.media.Media;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaFileUploadMethodType;
import co.jinear.core.model.enumtype.media.MediaFileUploadStatusType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/media_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/media_repository_revert.sql")
class MediaRepositoryTest extends BaseJpaTest {

    private static final String ACCOUNT_ID = "jpa-md-account";
    private static final String TASK_ID = "jpa-md-task";
    private static final String OTHER_TASK_ID = "jpa-md-other-task";

    @Autowired
    private MediaRepository mediaRepository;

    @Test
    void should_find_active_media_by_id() {
        Optional<Media> result = mediaRepository.findByMediaIdAndPassiveIdIsNull("jpa-md-file-a");

        assertThat(result).get().extracting(Media::getMediaKey).isEqualTo("jpa-md-key-file-a");
    }

    @Test
    void should_not_find_deleted_media_by_id() {
        Optional<Media> result = mediaRepository.findByMediaIdAndPassiveIdIsNull("jpa-md-file-deleted");

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_the_latest_active_media_of_related_object_by_file_type() {
        Optional<Media> result = mediaRepository.findFirstByRelatedObjectIdAndFileTypeAndPassiveIdIsNullOrderByCreatedDateDesc(ACCOUNT_ID, FileType.PROFILE_PIC);

        assertThat(result).get().extracting(Media::getMediaId).isEqualTo("jpa-md-pic-new");
    }

    @Test
    void should_find_no_latest_media_when_related_object_has_none_of_the_file_type() {
        Optional<Media> result = mediaRepository.findFirstByRelatedObjectIdAndFileTypeAndPassiveIdIsNullOrderByCreatedDateDesc(OTHER_TASK_ID, FileType.PROFILE_PIC);

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_active_media_by_key_and_related_object() {
        Optional<Media> result = mediaRepository.findFirstByMediaKeyAndRelatedObjectIdAndPassiveIdIsNull("jpa-md-key-file-b", TASK_ID);

        assertThat(result).get().extracting(Media::getMediaId).isEqualTo("jpa-md-file-b");
    }

    @Test
    void should_not_find_media_by_key_of_another_related_object() {
        Optional<Media> result = mediaRepository.findFirstByMediaKeyAndRelatedObjectIdAndPassiveIdIsNull("jpa-md-key-file-b", OTHER_TASK_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_active_media_by_id_related_object_and_upload_status() {
        Optional<Media> completed = mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull("jpa-md-file-a", TASK_ID, MediaFileUploadStatusType.COMPLETED);
        Optional<Media> waiting = mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull("jpa-md-file-a", TASK_ID, MediaFileUploadStatusType.WAITING);
        Optional<Media> otherRelatedObject = mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull("jpa-md-file-a", OTHER_TASK_ID, MediaFileUploadStatusType.COMPLETED);

        assertThat(completed).isPresent();
        assertThat(waiting).isEmpty();
        assertThat(otherRelatedObject).isEmpty();
    }

    @Test
    void should_not_find_deleted_media_by_id_related_object_and_upload_status() {
        Optional<Media> result = mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatusAndPassiveIdIsNull("jpa-md-file-deleted", TASK_ID, MediaFileUploadStatusType.COMPLETED);

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_deleted_media_when_passive_is_included() {
        Optional<Media> result = mediaRepository.findByMediaIdAndRelatedObjectIdAndUploadStatus("jpa-md-file-deleted", TASK_ID, MediaFileUploadStatusType.COMPLETED);

        assertThat(result).get().extracting(Media::getPassiveId).isEqualTo("jpa-passive");
    }

    @Test
    void should_find_all_completed_active_media_of_related_object_oldest_first() {
        List<Media> result = mediaRepository.findAllByRelatedObjectIdAndFileTypeAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID, FileType.TASK_FILE, MediaFileUploadStatusType.COMPLETED);

        assertThat(result).extracting(Media::getMediaId).containsExactly("jpa-md-file-a", "jpa-md-file-b");
    }

    @Test
    void should_find_all_media_of_related_object_filtered_by_file_type() {
        List<Media> result = mediaRepository.findAllByRelatedObjectIdAndFileTypeAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateAsc(TASK_ID, FileType.MATERIAL_MEDIA, MediaFileUploadStatusType.COMPLETED);

        assertThat(result).extracting(Media::getMediaId).containsExactly("jpa-md-material-media");
    }

    @Test
    void should_find_expired_temporary_public_media_only() {
        List<Media> result = mediaRepository.findAllByVisibilityAndPublicUntilBeforeAndPassiveIdIsNull(MediaVisibilityType.TEMP_PUBLIC, ZonedDateTime.parse("2026-06-01T00:00:00Z"));

        assertThat(result).extracting(Media::getMediaId).containsExactly("jpa-md-temp-expired");
    }

    @Test
    void should_find_no_expired_media_before_the_expiry_moment() {
        List<Media> result = mediaRepository.findAllByVisibilityAndPublicUntilBeforeAndPassiveIdIsNull(MediaVisibilityType.TEMP_PUBLIC, ZonedDateTime.parse("2025-12-30T00:00:00Z"));

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_active_media_by_related_object_and_key() {
        Optional<Media> result = mediaRepository.findFirstByRelatedObjectIdAndMediaKeyAndPassiveIdIsNull(TASK_ID, "jpa-md-key-file-a");
        Optional<Media> deleted = mediaRepository.findFirstByRelatedObjectIdAndMediaKeyAndPassiveIdIsNull(TASK_ID, "jpa-md-key-file-deleted");

        assertThat(result).get().extracting(Media::getMediaId).isEqualTo("jpa-md-file-a");
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_check_that_active_media_belongs_to_related_object() {
        boolean related = mediaRepository.existsByMediaIdAndRelatedObjectIdAndPassiveIdIsNull("jpa-md-file-a", TASK_ID);
        boolean otherRelatedObject = mediaRepository.existsByMediaIdAndRelatedObjectIdAndPassiveIdIsNull("jpa-md-file-a", OTHER_TASK_ID);
        boolean deleted = mediaRepository.existsByMediaIdAndRelatedObjectIdAndPassiveIdIsNull("jpa-md-file-deleted", TASK_ID);
        boolean missing = mediaRepository.existsByMediaIdAndRelatedObjectIdAndPassiveIdIsNull("jpa-md-missing", TASK_ID);

        assertThat(related).isTrue();
        assertThat(otherRelatedObject).isFalse();
        assertThat(deleted).isFalse();
        assertThat(missing).isFalse();
    }

    @Test
    void should_find_waiting_presigned_uploads_newest_first() {
        Page<Media> result = mediaRepository.findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(MediaFileUploadMethodType.PRESIGNED_URL, MediaFileUploadStatusType.WAITING, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Media::getMediaId).containsExactly("jpa-md-file-waiting-newer", "jpa-md-file-waiting");
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_page_waiting_presigned_uploads() {
        Page<Media> result = mediaRepository.findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(MediaFileUploadMethodType.PRESIGNED_URL, MediaFileUploadStatusType.WAITING, PageRequest.of(1, 1));

        assertThat(result.getContent()).extracting(Media::getMediaId).containsExactly("jpa-md-file-waiting");
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_find_waiting_legacy_uploads_apart_from_presigned_ones() {
        Page<Media> result = mediaRepository.findAllByUploadMethodAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateDesc(MediaFileUploadMethodType.LEGACY, MediaFileUploadStatusType.WAITING, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Media::getMediaId).containsExactly("jpa-md-file-waiting-legacy");
    }

    @Test
    void should_find_completed_media_of_several_related_objects_and_file_types_oldest_first() {
        List<Media> result = mediaRepository.findAllByRelatedObjectIdInAndFileTypeInAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateAsc(
                List.of(ACCOUNT_ID, OTHER_TASK_ID),
                List.of(FileType.PROFILE_PIC, FileType.TASK_FILE),
                MediaFileUploadStatusType.COMPLETED
        );

        assertThat(result).extracting(Media::getMediaId).containsExactly("jpa-md-pic-old", "jpa-md-pic-new", "jpa-md-file-other-task");
    }

    @Test
    void should_find_no_media_for_empty_related_object_ids_match() {
        List<Media> result = mediaRepository.findAllByRelatedObjectIdInAndFileTypeInAndUploadStatusAndPassiveIdIsNullOrderByCreatedDateAsc(
                List.of("jpa-md-unknown"),
                List.of(FileType.PROFILE_PIC),
                MediaFileUploadStatusType.COMPLETED
        );

        assertThat(result).isEmpty();
    }
}
