package co.jinear.core.service.mention;

import co.jinear.core.converter.mention.MentionConverter;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.repository.MentionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MentionRetrieveService {

    private final MentionRepository mentionRepository;
    private final MentionConverter mentionConverter;

    public List<MentionDto> retrievePendingMentionsOfNote(String noteId) {
        log.info("Retrieve pending mentions of note has started. noteId: {}", noteId);
        return mentionRepository.findAllBySourceTypeAndSourceIdAndNotificationStateAndPassiveIdIsNull(MentionSourceType.NOTE, noteId, MentionNotificationState.PENDING)
                .stream()
                .map(mentionConverter::map)
                .toList();
    }

    public List<MentionDto> retrievePendingMentionsInNotebookNotesLastEditedBefore(Date lastEditedBefore) {
        log.debug("Retrieve pending mentions in notebook notes has started. lastEditedBefore: {}", lastEditedBefore);
        return mentionRepository.findAllInNotebookNotesLastEditedBefore(MentionSourceType.NOTE, MentionNotificationState.PENDING, lastEditedBefore)
                .stream()
                .map(mentionConverter::map)
                .toList();
    }
}
