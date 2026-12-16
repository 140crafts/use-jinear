package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.payments.PaymentSettings;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentSettingsRepositoryTest extends BaseJpaTest {

    @Autowired
    private PaymentSettingsRepository paymentSettingsRepository;

    @Test
    void should_store_and_reload_the_last_sync_date_with_an_generated_id() {
        PaymentSettings settings = new PaymentSettings();
        settings.setLastSync(ZonedDateTime.parse("2026-01-01T10:00:00Z"));

        PaymentSettings saved = paymentSettingsRepository.saveAndFlush(settings);
        testEntityManager.clear();

        PaymentSettings reloaded = paymentSettingsRepository.findById(saved.getPaymentSettingsId()).orElseThrow();
        assertThat(saved.getPaymentSettingsId()).isNotBlank();
        assertThat(reloaded.getLastSync().toInstant()).isEqualTo(ZonedDateTime.parse("2026-01-01T10:00:00Z").toInstant());
        paymentSettingsRepository.deleteById(saved.getPaymentSettingsId());
    }
}
