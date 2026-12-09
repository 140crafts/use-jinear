package co.jinear.core.service.reminder.process.strategy;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.reminder.ReminderType;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class ReminderJobProcessStrategyFactoryTest extends BaseTest {

    @Mock
    private ReminderJobProcessStrategy taskStrategy;

    @Test
    void should_return_strategy_registered_for_the_type() {
        when(taskStrategy.getType()).thenReturn(ReminderType.TASK);
        ReminderJobProcessStrategyFactory reminderJobProcessStrategyFactory = new ReminderJobProcessStrategyFactory(List.of(taskStrategy));

        ReminderJobProcessStrategy result = reminderJobProcessStrategyFactory.getStrategy(ReminderType.TASK);

        assertThat(result).isSameAs(taskStrategy);
    }

    @Test
    void should_throw_exception_when_no_strategy_is_registered_for_the_type() {
        ReminderJobProcessStrategyFactory reminderJobProcessStrategyFactory = new ReminderJobProcessStrategyFactory(List.of());

        assertThatThrownBy(() -> reminderJobProcessStrategyFactory.getStrategy(ReminderType.TASK))
                .isInstanceOf(BusinessException.class);
    }
}
