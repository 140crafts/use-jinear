package co.jinear.core.service.notification.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.auth.NotSupportedAuthStrategyException;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class NotificationDeliveryStrategyFactoryTest extends BaseTest {

    @Mock
    private NotificationDeliveryStrategy firebaseStrategy;
    @Mock
    private NotificationDeliveryStrategy expoStrategy;

    @Test
    void should_return_the_strategy_registered_for_each_provider() {
        when(firebaseStrategy.getProviderType()).thenReturn(NotificationProviderType.FIREBASE);
        when(expoStrategy.getProviderType()).thenReturn(NotificationProviderType.EXPO);
        NotificationDeliveryStrategyFactory factory = new NotificationDeliveryStrategyFactory(List.of(firebaseStrategy, expoStrategy));

        NotificationDeliveryStrategy firebaseResult = factory.getStrategy(NotificationProviderType.FIREBASE);
        NotificationDeliveryStrategy expoResult = factory.getStrategy(NotificationProviderType.EXPO);

        assertThat(firebaseResult).isSameAs(firebaseStrategy);
        assertThat(expoResult).isSameAs(expoStrategy);
    }

    @Test
    void should_throw_exception_when_no_strategy_is_registered_for_the_provider() {
        when(firebaseStrategy.getProviderType()).thenReturn(NotificationProviderType.FIREBASE);
        NotificationDeliveryStrategyFactory factory = new NotificationDeliveryStrategyFactory(List.of(firebaseStrategy));

        assertThatThrownBy(() -> factory.getStrategy(NotificationProviderType.ONE_SIGNAL))
                .isInstanceOf(NotSupportedAuthStrategyException.class);
    }
}
