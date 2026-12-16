package co.jinear.core.service.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthRetentionServiceTest extends BaseTest {

    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;
    private static final long TOLERANCE_MILLIS = 60_000L;

    @Mock
    private OauthAuthorizationCodeService oauthAuthorizationCodeService;
    @Mock
    private OauthAuthorizationRequestService oauthAuthorizationRequestService;
    @Mock
    private OauthClientService oauthClientService;

    private OauthRetentionService oauthRetentionService;

    @BeforeEach
    void setUp() {
        oauthRetentionService = new OauthRetentionService(
                oauthAuthorizationCodeService,
                oauthAuthorizationRequestService,
                oauthClientService
        );
    }

    @Test
    void should_prune_spent_grants_after_one_day_and_unused_clients_after_seven_days() {
        when(oauthAuthorizationCodeService.purgeExpiredBefore(any(Date.class))).thenReturn(2);
        when(oauthAuthorizationRequestService.purgeExpiredBefore(any(Date.class))).thenReturn(1);
        when(oauthClientService.purgeUnusedDynamicClientsBefore(any(Date.class))).thenReturn(4);

        oauthRetentionService.pruneExpired();

        Date now = DateHelper.now();
        ArgumentCaptor<Date> codeCutoff = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<Date> requestCutoff = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<Date> clientCutoff = ArgumentCaptor.forClass(Date.class);
        verify(oauthAuthorizationCodeService).purgeExpiredBefore(codeCutoff.capture());
        verify(oauthAuthorizationRequestService).purgeExpiredBefore(requestCutoff.capture());
        verify(oauthClientService).purgeUnusedDynamicClientsBefore(clientCutoff.capture());
        assertThat(codeCutoff.getValue().getTime()).isCloseTo(now.getTime() - DAY_MILLIS, within(TOLERANCE_MILLIS));
        assertThat(requestCutoff.getValue().getTime()).isCloseTo(now.getTime() - DAY_MILLIS, within(TOLERANCE_MILLIS));
        assertThat(clientCutoff.getValue().getTime()).isCloseTo(now.getTime() - 7 * DAY_MILLIS, within(TOLERANCE_MILLIS));
    }

    @Test
    void should_run_when_there_is_nothing_to_prune() {
        when(oauthAuthorizationCodeService.purgeExpiredBefore(any(Date.class))).thenReturn(0);
        when(oauthAuthorizationRequestService.purgeExpiredBefore(any(Date.class))).thenReturn(0);
        when(oauthClientService.purgeUnusedDynamicClientsBefore(any(Date.class))).thenReturn(0);

        oauthRetentionService.pruneExpired();

        verify(oauthClientService).purgeUnusedDynamicClientsBefore(any(Date.class));
    }
}
