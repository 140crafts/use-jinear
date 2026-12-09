package co.jinear.core.converter.notification;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.notification.NotificationProviderType;
import co.jinear.core.model.enumtype.notification.NotificationTargetType;
import co.jinear.core.model.request.notification.NotificationTargetInitializeRequest;
import co.jinear.core.model.vo.notification.NotificationTargetInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTargetInitializeRequestConverterTest extends BaseTest {

    private final NotificationTargetInitializeRequestConverter converter = Mappers.getMapper(NotificationTargetInitializeRequestConverter.class);

    @Test
    void should_map() {
        NotificationTargetInitializeRequest request = new NotificationTargetInitializeRequest();
        request.setExternalTargetId("token-1");
        request.setTargetType(NotificationTargetType.WEBVIEW);
        request.setProviderType(NotificationProviderType.EXPO);

        NotificationTargetInitializeVo result = converter.convert(request, "account-1", "session-1");

        assertThat(result.getExternalTargetId()).isEqualTo("token-1");
        assertThat(result.getTargetType()).isEqualTo(NotificationTargetType.WEBVIEW);
        assertThat(result.getProviderType()).isEqualTo(NotificationProviderType.EXPO);
        assertThat(result.getAccountId()).isEqualTo("account-1");
        assertThat(result.getSessionInfoId()).isEqualTo("session-1");
    }

    @Test
    void should_map_default_web_target_type() {
        NotificationTargetInitializeRequest request = new NotificationTargetInitializeRequest();
        request.setExternalTargetId("token-1");
        request.setProviderType(NotificationProviderType.FIREBASE);

        NotificationTargetInitializeVo result = converter.convert(request, "account-1", "session-1");

        assertThat(result.getTargetType()).isEqualTo(NotificationTargetType.WEB);
    }
}
