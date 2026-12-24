package co.jinear.core.repository;

import co.jinear.core.model.entity.mention.Mention;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface MentionRepository extends JpaRepository<Mention, String> {

    Optional<Mention> findByMentionIdAndPassiveIdIsNull(String mentionId);

    List<Mention> findAllBySourceTypeAndSourceIdAndNotificationStateAndPassiveIdIsNull(MentionSourceType sourceType, String sourceId, MentionNotificationState notificationState);

    @Query("""
            select mention from Mention mention
                join Note note on note.noteId = mention.sourceId
                join RichText richText on richText.richTextId = note.richTextId
                    where
                        mention.sourceType = :sourceType and
                        mention.notificationState = :notificationState and
                        mention.passiveId is null and
                        note.notebookId is not null and
                        note.passiveId is null and
                        coalesce(richText.lastUpdatedDate, richText.createdDate) < :lastEditedBefore
                    order by mention.createdDate, mention.mentionId
                """)
    List<Mention> findAllInNotebookNotesLastEditedBefore(@Param("sourceType") MentionSourceType sourceType,
                                                         @Param("notificationState") MentionNotificationState notificationState,
                                                         @Param("lastEditedBefore") Date lastEditedBefore);
}
