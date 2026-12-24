package co.jinear.core.service.mention;

import co.jinear.core.converter.richtext.RichTextMentionConverter;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mention.InitializeMentionVo;
import co.jinear.core.model.vo.mention.NoteTextChangeVo;
import co.jinear.core.service.note.NoteRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteMentionTrackService {

    private final RichTextMentionConverter richTextMentionConverter;
    private final NoteRetrieveService noteRetrieveService;
    private final MentionRetrieveService mentionRetrieveService;
    private final MentionOperationService mentionOperationService;

    public void saveChangedMentionsAsPending(NoteTextChangeVo noteTextChangeVo) {
        Map<String, Long> mentionCountsBefore = richTextMentionConverter.countMentionsByAccountId(noteTextChangeVo.getHtmlBefore());
        Map<String, Long> mentionCountsAfter = richTextMentionConverter.countMentionsByAccountId(noteTextChangeVo.getHtmlAfter());
        Set<String> accountIdsWithChangedMentionCount = retrieveOtherAccountIdsWithChangedMentionCount(mentionCountsBefore, mentionCountsAfter, noteTextChangeVo.getChangedByAccountId());
        if (!accountIdsWithChangedMentionCount.isEmpty()) {
            savePendingMentionsOfAccountsWithoutOne(accountIdsWithChangedMentionCount, mentionCountsBefore, noteTextChangeVo);
        }
    }

    private Set<String> retrieveOtherAccountIdsWithChangedMentionCount(Map<String, Long> mentionCountsBefore, Map<String, Long> mentionCountsAfter, String changedByAccountId) {
        return Stream.of(mentionCountsBefore, mentionCountsAfter)
                .map(Map::keySet)
                .flatMap(Set::stream)
                .filter(Predicate.not(changedByAccountId::equals))
                .filter(accountId -> !Objects.equals(mentionCountsBefore.get(accountId), mentionCountsAfter.get(accountId)))
                .collect(Collectors.toSet());
    }

    private void savePendingMentionsOfAccountsWithoutOne(Set<String> accountIds, Map<String, Long> mentionCountsBefore, NoteTextChangeVo noteTextChangeVo) {
        NoteDto noteDto = noteRetrieveService.retrieve(noteTextChangeVo.getNoteId());
        Set<String> accountIdsWithPendingMention = mentionRetrieveService.retrievePendingMentionsOfNote(noteDto.getNoteId())
                .stream()
                .map(MentionDto::getMentionedAccountId)
                .collect(Collectors.toSet());
        accountIds.stream()
                .filter(Predicate.not(accountIdsWithPendingMention::contains))
                .map(accountId -> buildInitializeMentionVo(accountId, mentionCountsBefore.getOrDefault(accountId, 0L), noteDto, noteTextChangeVo))
                .forEach(mentionOperationService::initializeMention);
    }

    private InitializeMentionVo buildInitializeMentionVo(String mentionedAccountId, Long mentionCountBeforeChange, NoteDto noteDto, NoteTextChangeVo noteTextChangeVo) {
        InitializeMentionVo initializeMentionVo = new InitializeMentionVo();
        initializeMentionVo.setWorkspaceId(noteDto.getWorkspaceId());
        initializeMentionVo.setSourceType(MentionSourceType.NOTE);
        initializeMentionVo.setSourceId(noteDto.getNoteId());
        initializeMentionVo.setMentionedAccountId(mentionedAccountId);
        initializeMentionVo.setMentionedByAccountId(noteTextChangeVo.getChangedByAccountId());
        initializeMentionVo.setMentionedBySessionId(noteTextChangeVo.getChangedBySessionId());
        initializeMentionVo.setNotificationState(MentionNotificationState.PENDING);
        initializeMentionVo.setMentionCountBeforeChange(mentionCountBeforeChange);
        return initializeMentionVo;
    }
}
