package co.jinear.core.service.auth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.auth.NotSupportedAuthStrategyException;
import co.jinear.core.model.enumtype.auth.ProviderType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class AuthenticationStrategyFactoryTest extends BaseTest {

    @Mock
    private AuthenticationStrategy passwordStrategy;
    @Mock
    private AuthenticationStrategy otpStrategy;

    private AuthenticationStrategyFactory authenticationStrategyFactory;

    @BeforeEach
    void setUp() {
        when(passwordStrategy.getType()).thenReturn(ProviderType.PASSWORD_MAIL);
        when(otpStrategy.getType()).thenReturn(ProviderType.OTP_MAIL);
        authenticationStrategyFactory = new AuthenticationStrategyFactory(List.of(passwordStrategy, otpStrategy));
    }

    @Test
    void should_return_strategy_registered_for_provider_type() {
        assertThat(authenticationStrategyFactory.getStrategy(ProviderType.PASSWORD_MAIL)).isSameAs(passwordStrategy);
        assertThat(authenticationStrategyFactory.getStrategy(ProviderType.OTP_MAIL)).isSameAs(otpStrategy);
    }

    @Test
    void should_throw_exception_when_provider_type_has_no_strategy() {
        assertThatThrownBy(() -> authenticationStrategyFactory.getStrategy(ProviderType.SIGN_IN_WITH_APPLE))
                .isInstanceOf(NotSupportedAuthStrategyException.class)
                .hasMessage("common.error.system.unknown");
    }

    @Test
    void should_throw_exception_when_provider_type_is_missing() {
        assertThatThrownBy(() -> authenticationStrategyFactory.getStrategy(null))
                .isInstanceOf(NotSupportedAuthStrategyException.class);
    }
}
