package co.jinear.core.model.enumtype.vcs;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum VcsTokenWriteAccess {
    UNKNOWN(0),
    READ_ONLY(1),
    CAN_WRITE(2);

    private final int value;
}
