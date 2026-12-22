package co.jinear.core.model.enumtype.auth;

public enum SessionEndReason {
    LOGOUT,
    ENDED_BY_USER,
    PASSWORD_CHANGED,
    PASSWORD_RESET,
    PASSWORD_SET_BY_ADMIN,
    ACCOUNT_DELETED,
    CONNECTION_REVOKED
}
