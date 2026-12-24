package co.jinear.core.model.enumtype.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SessionEndReason {

    LOGOUT(0),
    ENDED_BY_USER(1),
    PASSWORD_CHANGED(2),
    PASSWORD_RESET(3),
    PASSWORD_SET_BY_ADMIN(4),
    ACCOUNT_DELETED(5),
    CONNECTION_REVOKED(6);

    private final int value;
}
