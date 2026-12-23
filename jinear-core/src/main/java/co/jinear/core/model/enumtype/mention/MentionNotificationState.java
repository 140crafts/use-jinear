package co.jinear.core.model.enumtype.mention;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MentionNotificationState {

    NOTIFIED(0),
    NO_ACCESS(1);

    private final int value;
}
