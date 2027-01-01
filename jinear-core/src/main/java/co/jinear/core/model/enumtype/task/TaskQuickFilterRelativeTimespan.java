package co.jinear.core.model.enumtype.task;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TaskQuickFilterRelativeTimespan {
    THIS_WEEK(0),
    THIS_MONTH(1);

    private final int value;
}
