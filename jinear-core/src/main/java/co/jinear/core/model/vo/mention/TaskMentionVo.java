package co.jinear.core.model.vo.mention;

import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class TaskMentionVo {

    private TaskDto taskDto;
    private MentionSourceType sourceType;
    private String sourceId;
    private String mentionedByAccountId;
    @Nullable
    private String mentionedBySessionId;
}
