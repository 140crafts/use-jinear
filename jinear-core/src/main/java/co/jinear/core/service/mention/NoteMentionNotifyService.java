package co.jinear.core.service.mention;

import co.jinear.core.converter.mention.MentionReachOutVoConverter;
import co.jinear.core.converter.richtext.RichTextMentionConverter;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.service.lock.LockService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.content.NoteContentRetrieveService;
import co.jinear.core.system.util.DateHelper;
import co.jinear.core.validator.note.NoteAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteMentionNotifyService {

    private static final int SECONDS_WITHOUT_AN_EDIT = 30;
    private static final String NOTIFY_LOCK_KEY = "pending-note-mentions";

    private final LockService lockService;
    private final MentionRetrieveService mentionRetrieveService;
    private final MentionOperationService mentionOperationService;
    private final NoteRetrieveService noteRetrieveService;
    private final NoteContentRetrieveService noteContentRetrieveService;
    private final NoteAccessValidator noteAccessValidator;
    private final RichTextMentionConverter richTextMentionConverter;
    private final MentionReachOutVoConverter mentionReachOutVoConverter;
    private final MentionReachOutService mentionReachOutService;

    public void notifyPendingMentionsOfNotesNotBeingEdited() {
        if (!tryAcquireNotifyLock()) {
            log.info("Notify pending note mentions skipped, another run is in progress.");
            return;
        }
        try {
            Date lastEditedBefore = DateHelper.substractSeconds(DateHelper.now(), SECONDS_WITHOUT_AN_EDIT);
            List<MentionDto> pendingMentions = mentionRetrieveService.retrievePendingMentionsInNotebookNotesLastEditedBefore(lastEditedBefore);
            Map<String, List<MentionDto>> pendingMentionsByNoteId = pendingMentions.stream()
                    .collect(Collectors.groupingBy(MentionDto::getSourceId));
            pendingMentionsByNoteId.forEach(this::tryNotifyMentionsOfNote);
        } finally {
            lockService.unlock(NOTIFY_LOCK_KEY, LockSourceType.NOTE_MENTION_NOTIFY);
        }
    }

    private void tryNotifyMentionsOfNote(String noteId, List<MentionDto> pendingMentionsOfNote) {
        try {
            NoteDto noteDto = noteRetrieveService.retrieve(noteId);
            NoteContentDto noteContentDto = noteContentRetrieveService.retrieve(noteDto);
            Map<String, Long> currentMentionCounts = richTextMentionConverter.countMentionsByAccountId(noteContentDto.getHtml());
            pendingMentionsOfNote.forEach(mentionDto -> tryNotify(mentionDto, noteDto, currentMentionCounts));
        } catch (Exception e) {
            log.error("Notify mentions of note has failed. noteId: {}", noteId, e);
        }
    }

    private void tryNotify(MentionDto mentionDto, NoteDto noteDto, Map<String, Long> currentMentionCounts) {
        try {
            MentionNotificationState notificationState = decideNotificationState(mentionDto, noteDto, currentMentionCounts);
            mentionOperationService.updateNotificationState(mentionDto.getMentionId(), notificationState);
            if (MentionNotificationState.NOTIFIED.equals(notificationState)) {
                MentionReachOutVo mentionReachOutVo = mentionReachOutVoConverter.mapNoteMention(mentionDto, noteDto);
                mentionReachOutService.notifyMentionedAccount(mentionDto.getMentionedAccountId(), mentionReachOutVo);
            }
        } catch (Exception e) {
            log.error("Notify note mention has failed. mentionId: {}", mentionDto.getMentionId(), e);
        }
    }

    private MentionNotificationState decideNotificationState(MentionDto mentionDto, NoteDto noteDto, Map<String, Long> currentMentionCounts) {
        Long currentMentionCount = currentMentionCounts.getOrDefault(mentionDto.getMentionedAccountId(), 0L);
        if (currentMentionCount <= mentionDto.getMentionCountBeforeChange()) {
            return MentionNotificationState.NO_NEW_MENTION;
        }
        return noteAccessValidator.hasNoteAccess(mentionDto.getMentionedAccountId(), noteDto)
                ? MentionNotificationState.NOTIFIED
                : MentionNotificationState.NO_ACCESS;
    }

    private boolean tryAcquireNotifyLock() {
        try {
            lockService.lock(NOTIFY_LOCK_KEY, LockSourceType.NOTE_MENTION_NOTIFY);
            return true;
        } catch (LockedException e) {
            return false;
        }
    }
}
