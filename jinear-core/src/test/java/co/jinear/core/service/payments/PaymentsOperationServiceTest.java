package co.jinear.core.service.payments;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.payments.ClientSubscriptionDtoToSubscriptionExternalDtoConverter;
import co.jinear.core.model.dto.payments.SubscriptionExternalDto;
import co.jinear.core.model.entity.payments.Subscription;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.service.client.paymentprocessor.PaymentProcessorClient;
import co.jinear.core.service.client.paymentprocessor.model.dto.PassthroughDetailDto;
import co.jinear.core.service.client.paymentprocessor.model.dto.purchase.PurchaseListingDto;
import co.jinear.core.service.client.paymentprocessor.model.dto.subscription.SubscriptionDto;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.PassthroughType;
import co.jinear.core.service.client.paymentprocessor.model.enumtype.SubscriptionStatus;
import co.jinear.core.service.client.paymentprocessor.model.response.purchase.PurchaseListingResponse;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentsOperationServiceTest extends BaseTest {

    private static final String PRODUCT_NAME = "JINEAR";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PAYMENTS_SUBSCRIPTION_ID = "paddle-subscription-1";
    private static final ZonedDateTime LAST_SYNC_DATE = ZonedDateTime.parse("2026-01-01T10:00:00+03:00");

    @Mock
    private PaymentProcessorClient paymentProcessorClient;
    @Mock
    private SubscriptionRetrieveService subscriptionRetrieveService;
    @Mock
    private ClientSubscriptionDtoToSubscriptionExternalDtoConverter clientSubscriptionDtoConverter;
    @Mock
    private SubscriptionOperationService subscriptionOperationService;
    @Mock
    private co.jinear.core.service.workspace.WorkspaceTierService workspaceTierService;

    private GenericJinearProperties genericJinearProperties;
    private PaymentsOperationService paymentsOperationService;

    @BeforeEach
    void setUp() {
        genericJinearProperties = new GenericJinearProperties();
        genericJinearProperties.setPaymentProcessorProductName(PRODUCT_NAME);
        paymentsOperationService = new PaymentsOperationService(
                paymentProcessorClient,
                subscriptionRetrieveService,
                clientSubscriptionDtoConverter,
                subscriptionOperationService,
                workspaceTierService,
                new Gson(),
                genericJinearProperties
        );
    }

    @Test
    void should_ask_the_processor_for_purchases_with_product_name_and_iso_offset_date() {
        givenPurchases(List.of());

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(paymentProcessorClient).retrievePurchasesAfter(PRODUCT_NAME, "2026-01-01T10:00:00+03:00");
        verifyNoInteractions(subscriptionRetrieveService, subscriptionOperationService, workspaceTierService);
    }

    @ParameterizedTest
    @EnumSource(value = SubscriptionStatus.class, names = {"ACTIVE", "TRIALING", "PAST_DUE"})
    void should_initialize_subscription_and_upgrade_workspace_when_a_new_subscription_is_in_use(SubscriptionStatus status) {
        SubscriptionExternalDto external = givenPurchasedSubscription(status);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.empty());

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        InOrder inOrder = Mockito.inOrder(workspaceTierService, subscriptionOperationService);
        inOrder.verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
        inOrder.verify(subscriptionOperationService).initializeSubscription(external);
        inOrder.verifyNoMoreInteractions();
    }

    @ParameterizedTest
    @EnumSource(value = SubscriptionStatus.class, names = {"PAUSED", "DELETED"})
    void should_initialize_subscription_without_changing_the_tier_when_a_new_subscription_is_not_in_use(SubscriptionStatus status) {
        SubscriptionExternalDto external = givenPurchasedSubscription(status);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.empty());

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(subscriptionOperationService).initializeSubscription(external);
        verifyNoInteractions(workspaceTierService);
    }

    @ParameterizedTest
    @EnumSource(value = SubscriptionStatus.class, names = {"PAUSED", "DELETED"})
    void should_downgrade_workspace_when_a_subscription_in_use_stops(SubscriptionStatus newStatus) {
        SubscriptionExternalDto external = givenPurchasedSubscription(newStatus);
        Subscription stored = storedSubscription(SubscriptionStatus.ACTIVE);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        InOrder inOrder = Mockito.inOrder(workspaceTierService, subscriptionOperationService);
        inOrder.verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.BASIC);
        inOrder.verify(subscriptionOperationService).updateSubscriptionStatus(stored, external.getSubscriptionStatus());
        inOrder.verifyNoMoreInteractions();
    }

    @ParameterizedTest
    @EnumSource(value = SubscriptionStatus.class, names = {"TRIALING", "PAST_DUE"})
    void should_downgrade_workspace_when_a_trialing_or_past_due_subscription_is_deleted(SubscriptionStatus oldStatus) {
        SubscriptionExternalDto external = givenPurchasedSubscription(SubscriptionStatus.DELETED);
        Subscription stored = storedSubscription(oldStatus);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.BASIC);
        verify(subscriptionOperationService).updateSubscriptionStatus(stored, external.getSubscriptionStatus());
    }

    @ParameterizedTest
    @EnumSource(value = SubscriptionStatus.class, names = {"ACTIVE", "TRIALING", "PAST_DUE"})
    void should_upgrade_workspace_when_a_stopped_subscription_is_in_use_again(SubscriptionStatus newStatus) {
        SubscriptionExternalDto external = givenPurchasedSubscription(newStatus);
        Subscription stored = storedSubscription(SubscriptionStatus.PAUSED);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        InOrder inOrder = Mockito.inOrder(workspaceTierService, subscriptionOperationService);
        inOrder.verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
        inOrder.verify(subscriptionOperationService).updateSubscriptionStatus(stored, external.getSubscriptionStatus());
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_upgrade_workspace_when_a_deleted_subscription_is_in_use_again() {
        SubscriptionExternalDto external = givenPurchasedSubscription(SubscriptionStatus.ACTIVE);
        Subscription stored = storedSubscription(SubscriptionStatus.DELETED);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(workspaceTierService).updateWorkspaceTier(WORKSPACE_ID, WorkspaceTier.PRO);
        verify(subscriptionOperationService).updateSubscriptionStatus(stored, external.getSubscriptionStatus());
    }

    @Test
    void should_only_update_status_when_the_subscription_stays_in_use() {
        SubscriptionExternalDto external = givenPurchasedSubscription(SubscriptionStatus.PAST_DUE);
        Subscription stored = storedSubscription(SubscriptionStatus.ACTIVE);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(subscriptionOperationService).updateSubscriptionStatus(stored, external.getSubscriptionStatus());
        verifyNoInteractions(workspaceTierService);
    }

    @Test
    void should_only_update_status_when_the_subscription_stays_stopped() {
        SubscriptionExternalDto external = givenPurchasedSubscription(SubscriptionStatus.DELETED);
        Subscription stored = storedSubscription(SubscriptionStatus.PAUSED);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(subscriptionOperationService).updateSubscriptionStatus(stored, external.getSubscriptionStatus());
        verifyNoInteractions(workspaceTierService);
    }

    @Test
    void should_not_update_the_status_when_the_workspace_passthrough_is_missing() {
        SubscriptionExternalDto external = new SubscriptionExternalDto();
        external.setPaymentsServiceSubscriptionId(PAYMENTS_SUBSCRIPTION_ID);
        external.setSubscriptionStatus(SubscriptionStatus.DELETED);
        external.setPassthroughDetails(Set.of(passthrough(PassthroughType.ACCOUNT_ID, ACCOUNT_ID)));
        SubscriptionDto clientDto = new SubscriptionDto();
        givenPurchases(List.of(clientDto));
        when(clientSubscriptionDtoConverter.convert(clientDto)).thenReturn(external);
        Subscription stored = storedSubscription(SubscriptionStatus.ACTIVE);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId(PAYMENTS_SUBSCRIPTION_ID)).thenReturn(Optional.of(stored));

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verifyNoInteractions(workspaceTierService, subscriptionOperationService);
    }

    @Test
    void should_go_on_with_the_next_subscription_when_one_of_them_fails() {
        SubscriptionDto failingClientDto = new SubscriptionDto();
        SubscriptionDto workingClientDto = new SubscriptionDto();
        SubscriptionExternalDto failingExternal = externalSubscription("paddle-failing", SubscriptionStatus.ACTIVE);
        SubscriptionExternalDto workingExternal = externalSubscription("paddle-working", SubscriptionStatus.PAUSED);
        givenPurchases(List.of(failingClientDto, workingClientDto));
        when(clientSubscriptionDtoConverter.convert(failingClientDto)).thenReturn(failingExternal);
        when(clientSubscriptionDtoConverter.convert(workingClientDto)).thenReturn(workingExternal);
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId("paddle-failing")).thenThrow(new IllegalStateException("database down"));
        when(subscriptionRetrieveService.retrieveSubscriptionWithPaymentServiceId("paddle-working")).thenReturn(Optional.empty());

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(subscriptionOperationService, never()).initializeSubscription(failingExternal);
        verify(subscriptionOperationService).initializeSubscription(workingExternal);
    }

    @Test
    void should_not_touch_workspace_tier_when_no_subscription_is_listed() {
        givenPurchases(List.of());

        paymentsOperationService.retrieveAndApplyLatestPayments(LAST_SYNC_DATE);

        verify(workspaceTierService, never()).updateWorkspaceTier(anyString(), any(WorkspaceTier.class));
    }

    private SubscriptionExternalDto givenPurchasedSubscription(SubscriptionStatus status) {
        SubscriptionDto clientDto = new SubscriptionDto();
        SubscriptionExternalDto external = externalSubscription(PAYMENTS_SUBSCRIPTION_ID, status);
        givenPurchases(List.of(clientDto));
        when(clientSubscriptionDtoConverter.convert(clientDto)).thenReturn(external);
        return external;
    }

    private void givenPurchases(List<SubscriptionDto> subscriptionDtoList) {
        PurchaseListingDto purchaseListingDto = new PurchaseListingDto();
        purchaseListingDto.setSubscriptionDtoList(subscriptionDtoList);
        purchaseListingDto.setOneOffPurchaseDtoList(List.of());
        PurchaseListingResponse purchaseListingResponse = new PurchaseListingResponse();
        purchaseListingResponse.setPurchaseListingDto(purchaseListingDto);
        when(paymentProcessorClient.retrievePurchasesAfter(PRODUCT_NAME, "2026-01-01T10:00:00+03:00")).thenReturn(purchaseListingResponse);
    }

    private SubscriptionExternalDto externalSubscription(String paymentsSubscriptionId, SubscriptionStatus status) {
        SubscriptionExternalDto external = new SubscriptionExternalDto();
        external.setPaymentsServiceSubscriptionId(paymentsSubscriptionId);
        external.setSubscriptionStatus(status);
        external.setPassthroughDetails(Set.of(
                passthrough(PassthroughType.WORKSPACE_ID, WORKSPACE_ID),
                passthrough(PassthroughType.ACCOUNT_ID, ACCOUNT_ID)
        ));
        return external;
    }

    private PassthroughDetailDto passthrough(PassthroughType passthroughType, String detailValue) {
        PassthroughDetailDto passthroughDetailDto = new PassthroughDetailDto();
        passthroughDetailDto.setPassthroughType(passthroughType);
        passthroughDetailDto.setDetailValue(detailValue);
        return passthroughDetailDto;
    }

    private Subscription storedSubscription(SubscriptionStatus status) {
        Subscription subscription = new Subscription();
        subscription.setSubscriptionId("subscription-1");
        subscription.setPaymentsServiceSubscriptionId(PAYMENTS_SUBSCRIPTION_ID);
        subscription.setSubscriptionStatus(status);
        subscription.setWorkspaceId(WORKSPACE_ID);
        return subscription;
    }
}
