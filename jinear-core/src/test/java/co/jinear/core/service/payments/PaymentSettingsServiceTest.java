package co.jinear.core.service.payments;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.payments.PaymentSettings;
import co.jinear.core.repository.PaymentSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentSettingsServiceTest extends BaseTest {

    @Mock
    private PaymentSettingsRepository paymentSettingsRepository;

    private PaymentSettingsService paymentSettingsService;

    @BeforeEach
    void setUp() {
        paymentSettingsService = new PaymentSettingsService(paymentSettingsRepository);
    }

    @Test
    void should_retrieve_the_first_stored_settings() {
        PaymentSettings first = new PaymentSettings();
        PaymentSettings second = new PaymentSettings();
        when(paymentSettingsRepository.findAll()).thenReturn(List.of(first, second));

        PaymentSettings retrieved = paymentSettingsService.retrieveSettings();

        assertThat(retrieved).isSameAs(first);
        verify(paymentSettingsRepository, never()).save(any(PaymentSettings.class));
    }

    @Test
    void should_initialize_settings_with_a_sync_date_about_99_years_ago_when_none_is_stored() {
        when(paymentSettingsRepository.findAll()).thenReturn(List.of());
        when(paymentSettingsRepository.save(any(PaymentSettings.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ZonedDateTime before = ZonedDateTime.now();

        PaymentSettings retrieved = paymentSettingsService.retrieveSettings();

        assertThat(retrieved.getLastSync()).isBefore(before.minusYears(98));
        assertThat(retrieved.getLastSync()).isAfter(before.minusYears(100));
    }

    @Test
    void should_update_last_sync_date_of_the_stored_settings() {
        PaymentSettings stored = new PaymentSettings();
        stored.setLastSync(ZonedDateTime.parse("2020-01-01T00:00:00Z"));
        ZonedDateTime newDate = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        when(paymentSettingsRepository.findAll()).thenReturn(List.of(stored));

        paymentSettingsService.updateLastSyncDate(newDate);

        ArgumentCaptor<PaymentSettings> captor = ArgumentCaptor.forClass(PaymentSettings.class);
        verify(paymentSettingsRepository).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(stored);
        assertThat(captor.getValue().getLastSync()).isEqualTo(newDate);
    }

    @Test
    void should_retrieve_last_sync_date_of_the_stored_settings() {
        PaymentSettings stored = new PaymentSettings();
        ZonedDateTime lastSync = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        stored.setLastSync(lastSync);
        when(paymentSettingsRepository.findAll()).thenReturn(List.of(stored));

        ZonedDateTime retrieved = paymentSettingsService.retrieveLastSyncDate();

        assertThat(retrieved).isEqualTo(lastSync);
    }
}
