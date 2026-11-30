package co.jinear.core.model.enumtype.task;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TaskCustomFieldType {
    TEXT(0),
    NUMBER(1),
    SELECT(2),
    MEMBER(3),
    DATE(4),
    CHECKBOX(5);

    private final int value;
}
