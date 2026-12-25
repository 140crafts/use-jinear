package co.jinear.core.model.vo.mention;

import co.jinear.core.model.enumtype.mention.MentionSourceType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class MentionReachOutVo {

    private MentionSourceType sourceType;
    private String workspaceId;
    @Nullable
    private String projectId;
    @Nullable
    private String taskId;
    @Nullable
    private String taskTag;
    @Nullable
    private String text;
    @Nullable
    private String url;
    private String mentionedByAccountId;
    @Nullable
    private String mentionedBySessionId;
}
