package co.jinear.core.model.enumtype.mention;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MentionSourceType {

    TASK_DESCRIPTION(0),
    TASK_COMMENT(1);

    private final int value;
}
