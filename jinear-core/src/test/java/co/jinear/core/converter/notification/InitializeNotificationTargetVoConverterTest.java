package co.jinear.core.converter.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.notification.NotificationTarget;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationTargetType;
import co.jinear.core.model.vo.notification.NotificationTargetInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeNotificationTargetVoConverterTest extends BaseTest {

    private final InitializeNotificationTargetVoConverter converter = Mappers.getMapper(InitializeNotificationTargetVoConverter.class);

    @Test
    void should_map() {
        NotificationTargetInitializeVo vo = new NotificationTargetInitializeVo();
        vo.setExternalTargetId("token-1");
        vo.setAccountId("account-1");
        vo.setSessionInfoId("session-1");
        vo.setTargetType(NotificationTargetType.WEB);
        vo.setProviderType(NotificationProviderType.FIREBASE);

        NotificationTarget result = converter.convert(vo);

        assertThat(result.getExternalTargetId()).isEqualTo("token-1");
        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.getSessionInfoId()).isEqualTo("session-1");
        assertThat(result.getTargetType()).isEqualTo(NotificationTargetType.WEB);
        assertThat(result.getProviderType()).isEqualTo(NotificationProviderType.FIREBASE);
        assertThat(result.getNotificationTargetId()).isNull();
    }
}
