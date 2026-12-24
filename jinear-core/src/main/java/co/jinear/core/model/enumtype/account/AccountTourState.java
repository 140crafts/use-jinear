package co.jinear.core.model.enumtype.account;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AccountTourState {

    NOT_OFFERED(0),
    WAITING(1),
    COMPLETED(2),
    SKIPPED(3);

    private final int value;
}
