package co.jinear.core.service.integration.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.integration.IntegrationProvider;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class IntegrationCalendarRetrieveStrategyFactoryTest extends BaseTest {

    @Mock
    private IntegrationCalendarRetrieveStrategy googleStrategy;

    @Test
    void should_return_the_strategy_registered_for_the_provider() {
        when(googleStrategy.getProvider()).thenReturn(IntegrationProvider.GOOGLE);
        IntegrationCalendarRetrieveStrategyFactory factory = new IntegrationCalendarRetrieveStrategyFactory(List.of(googleStrategy));

        IntegrationCalendarRetrieveStrategy result = factory.getStrategy(IntegrationProvider.GOOGLE);

        assertThat(result).isSameAs(googleStrategy);
    }

    @Test
    void should_throw_exception_when_no_strategy_is_registered_for_the_provider() {
        IntegrationCalendarRetrieveStrategyFactory factory = new IntegrationCalendarRetrieveStrategyFactory(List.of());

        assertThatThrownBy(() -> factory.getStrategy(IntegrationProvider.GOOGLE))
                .isInstanceOf(BusinessException.class);
    }
}
