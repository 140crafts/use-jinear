package co.jinear.core.manager.payments;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.payments.PaymentSettingsService;
import co.jinear.core.service.payments.PaymentsOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.Duration;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentsManagerTest extends BaseTest {

    @Mock
    private PaymentsOperationService paymentsOperationService;
    @Mock
    private PaymentSettingsService paymentSettingsService;

    private GenericJinearProperties genericJinearProperties;
    private PaymentsManager paymentsManager;

    @BeforeEach
    void setUp() {
        genericJinearProperties = new GenericJinearProperties();
        paymentsManager = new PaymentsManager(paymentsOperationService, paymentSettingsService, genericJinearProperties);
    }

    @Test
    void should_apply_payments_since_one_hour_before_the_last_sync_and_record_the_new_sync_date() {
        genericJinearProperties.setRemovePricing(Boolean.FALSE);
        ZonedDateTime lastSyncDate = ZonedDateTime.parse("2026-01-01T10:00:00Z");
        when(paymentSettingsService.retrieveLastSyncDate()).thenReturn(lastSyncDate);
        ZonedDateTime before = ZonedDateTime.now();

        BaseResponse response = paymentsManager.retrieveAndApplyLatestPayments();

        assertThat(response).isNotNull();
        ArgumentCaptor<ZonedDateTime> updatedCaptor = ArgumentCaptor.forClass(ZonedDateTime.class);
        InOrder inOrder = Mockito.inOrder(paymentSettingsService, paymentsOperationService);
        inOrder.verify(paymentSettingsService).retrieveLastSyncDate();
        inOrder.verify(paymentsOperationService).retrieveAndApplyLatestPayments(lastSyncDate.minusHours(1));
        inOrder.verify(paymentSettingsService).updateLastSyncDate(updatedCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        assertThat(updatedCaptor.getValue()).isAfterOrEqualTo(before);
        assertThat(Duration.between(before, updatedCaptor.getValue())).isLessThan(Duration.ofSeconds(5));
    }

    @Test
    void should_do_nothing_when_pricing_is_removed() {
        genericJinearProperties.setRemovePricing(Boolean.TRUE);

        BaseResponse response = paymentsManager.retrieveAndApplyLatestPayments();

        assertThat(response).isNotNull();
        verifyNoInteractions(paymentSettingsService, paymentsOperationService);
    }

    @Test
    void should_do_nothing_when_the_pricing_flag_is_null() {
        genericJinearProperties.setRemovePricing(null);

        BaseResponse response = paymentsManager.retrieveAndApplyLatestPayments();

        assertThat(response).isNotNull();
        verifyNoInteractions(paymentSettingsService, paymentsOperationService);
    }

    @Test
    void should_not_record_the_sync_date_when_applying_payments_fails() {
        genericJinearProperties.setRemovePricing(Boolean.FALSE);
        ZonedDateTime lastSyncDate = ZonedDateTime.parse("2026-01-01T10:00:00Z");
        when(paymentSettingsService.retrieveLastSyncDate()).thenReturn(lastSyncDate);
        doThrow(new IllegalStateException("processor down")).when(paymentsOperationService).retrieveAndApplyLatestPayments(lastSyncDate.minusHours(1));

        assertThatThrownBy(() -> paymentsManager.retrieveAndApplyLatestPayments())
                .isInstanceOf(IllegalStateException.class);

        verify(paymentSettingsService, Mockito.never()).updateLastSyncDate(any(ZonedDateTime.class));
    }
}
