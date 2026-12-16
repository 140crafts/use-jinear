package co.jinear.core.service.auth.apple;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.IdTokenPayloadToAppleUserConverter;
import co.jinear.core.model.entity.account.AppleUser;
import co.jinear.core.repository.AppleUserRepository;
import co.jinear.core.service.client.apple.model.IdTokenPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppleUserOperationServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String APPLE_SUB = "apple-sub-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private AppleUserRepository appleUserRepository;
    @Mock
    private IdTokenPayloadToAppleUserConverter idTokenPayloadToAppleUserConverter;

    private AppleUserOperationService appleUserOperationService;

    @BeforeEach
    void setUp() {
        appleUserOperationService = new AppleUserOperationService(
                appleUserRepository,
                idTokenPayloadToAppleUserConverter
        );
    }

    @Test
    void should_save_apple_user_mapped_from_id_token() {
        IdTokenPayload idTokenPayload = new IdTokenPayload();
        AppleUser appleUser = new AppleUser();
        when(idTokenPayloadToAppleUserConverter.map(idTokenPayload, ACCOUNT_ID)).thenReturn(appleUser);

        appleUserOperationService.initialize(idTokenPayload, ACCOUNT_ID);

        verify(appleUserRepository).save(appleUser);
    }

    @Test
    void should_return_account_id_of_active_apple_user() {
        AppleUser appleUser = new AppleUser();
        appleUser.setAccountId(ACCOUNT_ID);
        when(appleUserRepository.findByExternalAppleIdAndPassiveIdIsNull(APPLE_SUB)).thenReturn(Optional.of(appleUser));

        Optional<String> accountId = appleUserOperationService.retrieveAccountIdWithAppleUserId(APPLE_SUB);

        assertThat(accountId).contains(ACCOUNT_ID);
    }

    @Test
    void should_return_empty_when_apple_user_is_unknown() {
        when(appleUserRepository.findByExternalAppleIdAndPassiveIdIsNull(APPLE_SUB)).thenReturn(Optional.empty());

        Optional<String> accountId = appleUserOperationService.retrieveAccountIdWithAppleUserId(APPLE_SUB);

        assertThat(accountId).isEmpty();
    }

    @Test
    void should_delete_apple_user_of_account_with_passive_and_current_date() {
        Date before = new Date();

        appleUserOperationService.deleteWithAccountId(ACCOUNT_ID, PASSIVE_ID);

        ArgumentCaptor<Date> dateCaptor = ArgumentCaptor.forClass(Date.class);
        verify(appleUserRepository).deleteAppleUser(eq(ACCOUNT_ID), eq(PASSIVE_ID), dateCaptor.capture());
        assertThat(dateCaptor.getValue()).isAfterOrEqualTo(before).isBeforeOrEqualTo(new Date());
    }
}
