package co.jinear.core.model.enumtype.project;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectStateType {

    ARCHIVED(-1),
    ACTIVE(0);

    private final int value;
}
