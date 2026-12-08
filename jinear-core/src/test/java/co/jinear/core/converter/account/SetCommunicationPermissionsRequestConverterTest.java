package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.account.SetCommunicationPermissionsRequest;
import co.jinear.core.model.vo.account.UpdateAccountCommunicationPermissionsVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class SetCommunicationPermissionsRequestConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    private final SetCommunicationPermissionsRequestConverter setCommunicationPermissionsRequestConverter = Mappers.getMapper(SetCommunicationPermissionsRequestConverter.class);

    @Test
    void should_map_permissions_with_account() {
        SetCommunicationPermissionsRequest setCommunicationPermissionsRequest = new SetCommunicationPermissionsRequest();
        setCommunicationPermissionsRequest.setEmail(Boolean.TRUE);
        setCommunicationPermissionsRequest.setPushNotification(Boolean.FALSE);

        UpdateAccountCommunicationPermissionsVo updateVo = setCommunicationPermissionsRequestConverter.convert(ACCOUNT_ID, setCommunicationPermissionsRequest);

        assertThat(updateVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(updateVo.getEmail()).isTrue();
        assertThat(updateVo.getPushNotification()).isFalse();
    }

    @Test
    void should_map_missing_permissions_as_off() {
        UpdateAccountCommunicationPermissionsVo updateVo = setCommunicationPermissionsRequestConverter.convert(ACCOUNT_ID, new SetCommunicationPermissionsRequest());

        assertThat(updateVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(updateVo.getEmail()).isFalse();
        assertThat(updateVo.getPushNotification()).isFalse();
    }
}
