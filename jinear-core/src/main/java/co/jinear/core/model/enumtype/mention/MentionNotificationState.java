package co.jinear.core.model.enumtype.mention;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MentionNotificationState {

    NOTIFIED(0),
    NO_ACCESS(1),
    PENDING(2),
    NO_NEW_MENTION(3);

    private final int value;
}
