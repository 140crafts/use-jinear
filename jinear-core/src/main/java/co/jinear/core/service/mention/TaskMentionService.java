package co.jinear.core.service.mention;

import co.jinear.core.converter.mention.MentionReachOutVoConverter;
import co.jinear.core.converter.richtext.RichTextMentionConverter;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.CommentDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mention.InitializeMentionVo;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.mention.TaskMentionVo;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import static co.jinear.core.system.NormalizeHelper.EMPTY_STRING;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskMentionService {

    private final RichTextMentionConverter richTextMentionConverter;
    private final RichTextRetrieveService richTextRetrieveService;
    private final TaskAccessValidator taskAccessValidator;
    private final MentionReachOutVoConverter mentionReachOutVoConverter;
    private final MentionReachOutService mentionReachOutService;
    private final MentionOperationService mentionOperationService;

    public void saveAndNotifyMentionsOfNewTask(String performedBy, String performingAccountSessionId, TaskDto taskDto) {
        String description = retrieveDescription(taskDto);
        TaskMentionVo taskMentionVo = buildTaskMentionVo(performedBy, performingAccountSessionId, taskDto, MentionSourceType.TASK_DESCRIPTION, taskDto.getTaskId());
        saveAndNotifyNewMentions(EMPTY_STRING, description, taskMentionVo);
    }

    public void saveAndNotifyMentionsAddedToDescription(String performedBy, String performingAccountSessionId, TaskDto before, TaskDto after) {
        String descriptionBefore = retrieveDescription(before);
        String descriptionAfter = retrieveDescription(after);
        TaskMentionVo taskMentionVo = buildTaskMentionVo(performedBy, performingAccountSessionId, after, MentionSourceType.TASK_DESCRIPTION, after.getTaskId());
        saveAndNotifyNewMentions(descriptionBefore, descriptionAfter, taskMentionVo);
    }

    public void saveAndNotifyMentionsOfNewComment(String performedBy, String performingAccountSessionId, CommentDto commentDto, TaskDto taskDto) {
        String comment = richTextRetrieveService.retrieveOptional(commentDto.getRichTextId())
                .map(RichTextDto::getValue)
                .orElse(EMPTY_STRING);
        TaskMentionVo taskMentionVo = buildTaskMentionVo(performedBy, performingAccountSessionId, taskDto, MentionSourceType.TASK_COMMENT, commentDto.getCommentId());
        saveAndNotifyNewMentions(EMPTY_STRING, comment, taskMentionVo);
    }

    private void saveAndNotifyNewMentions(String htmlBefore, String htmlAfter, TaskMentionVo taskMentionVo) {
        Set<String> newlyMentionedAccountIds = richTextMentionConverter.retrieveAccountIdsMentionedMoreTimesThanBefore(htmlBefore, htmlAfter);
        newlyMentionedAccountIds.stream()
                .filter(Predicate.not(taskMentionVo.getMentionedByAccountId()::equals))
                .forEach(mentionedAccountId -> trySaveAndNotify(mentionedAccountId, taskMentionVo));
    }

    private void trySaveAndNotify(String mentionedAccountId, TaskMentionVo taskMentionVo) {
        try {
            MentionNotificationState notificationState = notifyIfAccountHasTaskAccess(mentionedAccountId, taskMentionVo);
            InitializeMentionVo initializeMentionVo = buildInitializeMentionVo(mentionedAccountId, taskMentionVo, notificationState);
            mentionOperationService.initializeMention(initializeMentionVo);
        } catch (Exception e) {
            log.error("Save and notify mention has failed. mentionedAccountId: {}, sourceType: {}, sourceId: {}", mentionedAccountId, taskMentionVo.getSourceType(), taskMentionVo.getSourceId(), e);
        }
    }

    private MentionNotificationState notifyIfAccountHasTaskAccess(String mentionedAccountId, TaskMentionVo taskMentionVo) {
        if (!taskAccessValidator.hasTaskAccess(mentionedAccountId, taskMentionVo.getTaskDto())) {
            log.info("Mentioned account has no task access, it is not notified. mentionedAccountId: {}, taskId: {}", mentionedAccountId, taskMentionVo.getTaskDto().getTaskId());
            return MentionNotificationState.NO_ACCESS;
        }
        MentionReachOutVo mentionReachOutVo = mentionReachOutVoConverter.mapTaskMention(taskMentionVo);
        mentionReachOutService.notifyMentionedAccount(mentionedAccountId, mentionReachOutVo);
        return MentionNotificationState.NOTIFIED;
    }

    private String retrieveDescription(TaskDto taskDto) {
        return Optional.of(taskDto)
                .map(TaskDto::getDescription)
                .map(RichTextDto::getValue)
                .orElse(EMPTY_STRING);
    }

    private TaskMentionVo buildTaskMentionVo(String performedBy, String performingAccountSessionId, TaskDto taskDto, MentionSourceType sourceType, String sourceId) {
        TaskMentionVo taskMentionVo = new TaskMentionVo();
        taskMentionVo.setTaskDto(taskDto);
        taskMentionVo.setSourceType(sourceType);
        taskMentionVo.setSourceId(sourceId);
        taskMentionVo.setMentionedByAccountId(performedBy);
        taskMentionVo.setMentionedBySessionId(performingAccountSessionId);
        return taskMentionVo;
    }

    private InitializeMentionVo buildInitializeMentionVo(String mentionedAccountId, TaskMentionVo taskMentionVo, MentionNotificationState notificationState) {
        InitializeMentionVo initializeMentionVo = new InitializeMentionVo();
        initializeMentionVo.setWorkspaceId(taskMentionVo.getTaskDto().getWorkspaceId());
        initializeMentionVo.setSourceType(taskMentionVo.getSourceType());
        initializeMentionVo.setSourceId(taskMentionVo.getSourceId());
        initializeMentionVo.setMentionedAccountId(mentionedAccountId);
        initializeMentionVo.setMentionedByAccountId(taskMentionVo.getMentionedByAccountId());
        initializeMentionVo.setMentionedBySessionId(taskMentionVo.getMentionedBySessionId());
        initializeMentionVo.setNotificationState(notificationState);
        return initializeMentionVo;
    }
}
