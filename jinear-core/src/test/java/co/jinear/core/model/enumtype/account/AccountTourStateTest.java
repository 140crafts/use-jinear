package co.jinear.core.model.enumtype.account;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountTourStateTest extends BaseTest {

    @Test
    void should_keep_the_database_values_that_the_app_reads() {
        assertThat(AccountTourState.NOT_OFFERED.getValue()).isZero();
        assertThat(AccountTourState.WAITING.getValue()).isEqualTo(1);
        assertThat(AccountTourState.COMPLETED.getValue()).isEqualTo(2);
        assertThat(AccountTourState.SKIPPED.getValue()).isEqualTo(3);
    }
}
