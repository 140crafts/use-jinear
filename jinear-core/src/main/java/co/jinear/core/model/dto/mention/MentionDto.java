package co.jinear.core.model.dto.mention;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class MentionDto extends BaseDto {

    private String mentionId;
    private String workspaceId;
    private MentionSourceType sourceType;
    private String sourceId;
    private String mentionedAccountId;
    private String mentionedByAccountId;
    @Nullable
    private String mentionedBySessionId;
    private MentionNotificationState notificationState;
    @Nullable
    private Long mentionCountBeforeChange;
}
