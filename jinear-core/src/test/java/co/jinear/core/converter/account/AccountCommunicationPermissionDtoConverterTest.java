package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.entity.account.AccountCommunicationPermission;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class AccountCommunicationPermissionDtoConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final Date CREATED_DATE = new Date(1_767_261_600_000L);
    private static final Date LAST_UPDATED_DATE = new Date(1_767_265_200_000L);

    private final AccountCommunicationPermissionDtoConverter accountCommunicationPermissionDtoConverter = Mappers.getMapper(AccountCommunicationPermissionDtoConverter.class);

    @Test
    void should_map() {
        AccountCommunicationPermission accountCommunicationPermission = new AccountCommunicationPermission();
        accountCommunicationPermission.setAccountCommunicationPermissionId("permission-1");
        accountCommunicationPermission.setAccountId(ACCOUNT_ID);
        accountCommunicationPermission.setEmail(Boolean.TRUE);
        accountCommunicationPermission.setPushNotification(Boolean.FALSE);
        accountCommunicationPermission.setCreatedDate(CREATED_DATE);
        accountCommunicationPermission.setLastUpdatedDate(LAST_UPDATED_DATE);
        accountCommunicationPermission.setPassiveId(PASSIVE_ID);

        AccountCommunicationPermissionDto accountCommunicationPermissionDto = accountCommunicationPermissionDtoConverter.convert(accountCommunicationPermission);

        assertThat(accountCommunicationPermissionDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountCommunicationPermissionDto.getEmail()).isTrue();
        assertThat(accountCommunicationPermissionDto.getPushNotification()).isFalse();
        assertThat(accountCommunicationPermissionDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(accountCommunicationPermissionDto.getLastUpdatedDate()).isEqualTo(LAST_UPDATED_DATE);
        assertThat(accountCommunicationPermissionDto.getPassiveId()).isEqualTo(PASSIVE_ID);
    }
}
