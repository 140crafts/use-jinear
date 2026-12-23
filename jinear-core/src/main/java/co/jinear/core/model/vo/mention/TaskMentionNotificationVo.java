package co.jinear.core.model.vo.mention;

import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class TaskMentionNotificationVo {

    private TaskDto taskDto;
    private MentionSourceType sourceType;
    private String mentionedAccountId;
    private String mentionedAccountEmail;
    private LocaleType mentionedAccountLocaleType;
    private Boolean hasPushNotificationPermission;
    private String mentionedByUsername;
    @Nullable
    private String mentionedBySessionId;
}
