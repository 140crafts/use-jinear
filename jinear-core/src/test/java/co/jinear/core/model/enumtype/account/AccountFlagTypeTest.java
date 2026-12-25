package co.jinear.core.model.enumtype.account;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccountFlagTypeTest extends BaseTest {

    @Test
    void should_keep_unique_database_values() {
        assertThat(AccountFlagType.values())
                .extracting(AccountFlagType::getValue)
                .doesNotHaveDuplicates();
    }
}
