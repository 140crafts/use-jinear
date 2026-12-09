package co.jinear.core.converter.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notification.NotificationTargetDto;
import co.jinear.core.model.entity.notification.NotificationTarget;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationTargetType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTargetDtoConverterTest extends BaseTest {

    private final NotificationTargetDtoConverter converter = Mappers.getMapper(NotificationTargetDtoConverter.class);

    @Test
    void should_map() {
        NotificationTarget notificationTarget = new NotificationTarget();
        notificationTarget.setExternalTargetId("token-1");
        notificationTarget.setAccountId("account-1");
        notificationTarget.setSessionInfoId("session-1");
        notificationTarget.setTargetType(NotificationTargetType.WEBVIEW);
        notificationTarget.setProviderType(NotificationProviderType.EXPO);

        NotificationTargetDto result = converter.convert(notificationTarget);

        assertThat(result.getExternalTargetId()).isEqualTo("token-1");
        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.getSessionInfoId()).isEqualTo("session-1");
        assertThat(result.getTargetType()).isEqualTo(NotificationTargetType.WEBVIEW);
        assertThat(result.getProviderType()).isEqualTo(NotificationProviderType.EXPO);
    }
}
