package co.jinear.core.model.enumtype.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProviderType {
    OAUTH_MAIL,
    OTP_MAIL,
    PASSWORD_MAIL,
    SIGN_IN_WITH_APPLE,
    // Keep: rows in the session_info table can hold this value after its login flow is removed.
    SINGLE_USE_LOGIN_TOKEN,
    OAUTH_CONNECTION;
}
