package co.jinear.core.model.enumtype.mention;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MentionSourceType {

    TASK_DESCRIPTION(0),
    TASK_COMMENT(1),
    NOTE(2);

    private final int value;
}
