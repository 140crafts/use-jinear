package co.jinear.core.model.enumtype.token;

public enum TokenType {
    SMS_LOGIN,
    EMAIL_LOGIN,
    WEB_USERNAME_LOGIN,
    BOOKING_EMAIL_VALIDATION,
    CONTINUE_AS_LOGIN_TOKEN,
    CONFIRM_EMAIL,
    RESET_PASSWORD,
    WORKSPACE_INVITATION,
    ACCOUNT_DELETION,
    // Keep: rows in the token table can hold this value after its login flow is removed.
    SINGLE_USE_LOGIN_TOKEN;
}