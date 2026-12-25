package co.jinear.core.converter.mention;

import co.jinear.core.converter.task.TaskTagConverter;
import co.jinear.core.converter.task.TaskUrlConverter;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.model.vo.mention.TaskMentionVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MentionReachOutVoConverter {

    private static final String TASK_TEXT = "[%s] %s";

    private final TaskTagConverter taskTagConverter;
    private final TaskUrlConverter taskUrlConverter;

    public MentionReachOutVo mapTaskMention(TaskMentionVo taskMentionVo) {
        TaskDto taskDto = taskMentionVo.getTaskDto();
        String taskTag = taskTagConverter.retrieveTaskTag(taskDto);
        String text = TASK_TEXT.formatted(taskTag, taskDto.getTitle());
        String url = taskUrlConverter.taskUrl(taskDto);

        MentionReachOutVo mentionReachOutVo = new MentionReachOutVo();
        mentionReachOutVo.setSourceType(taskMentionVo.getSourceType());
        mentionReachOutVo.setWorkspaceId(taskDto.getWorkspaceId());
        mentionReachOutVo.setProjectId(taskDto.getProjectId());
        mentionReachOutVo.setTaskId(taskDto.getTaskId());
        mentionReachOutVo.setTaskTag(taskTag);
        mentionReachOutVo.setText(text);
        mentionReachOutVo.setUrl(url);
        mentionReachOutVo.setMentionedByAccountId(taskMentionVo.getMentionedByAccountId());
        mentionReachOutVo.setMentionedBySessionId(taskMentionVo.getMentionedBySessionId());
        return mentionReachOutVo;
    }

    public MentionReachOutVo mapNoteMention(MentionDto mentionDto, NoteDto noteDto) {
        MentionReachOutVo mentionReachOutVo = new MentionReachOutVo();
        mentionReachOutVo.setSourceType(mentionDto.getSourceType());
        mentionReachOutVo.setWorkspaceId(noteDto.getWorkspaceId());
        mentionReachOutVo.setText(noteDto.getTitle());
        mentionReachOutVo.setUrl(noteDto.getUrl());
        mentionReachOutVo.setMentionedByAccountId(mentionDto.getMentionedByAccountId());
        mentionReachOutVo.setMentionedBySessionId(mentionDto.getMentionedBySessionId());
        return mentionReachOutVo;
    }
}
