package co.jinear.core.service.notification.client.expo;

import co.jinear.core.config.properties.ExpoProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.service.notification.client.expo.request.ExpoPushNotificationRequest;
import co.jinear.core.service.notification.client.expo.response.ExpoPushNotificationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpoPushNotificationApiRestClientTest extends BaseTest {

    @Mock
    private RestTemplate expoRestTemplate;
    @Mock
    private ExpoProperties expoProperties;

    private ExpoPushNotificationApiRestClient expoPushNotificationApiRestClient;

    @BeforeEach
    void setUp() {
        expoPushNotificationApiRestClient = new ExpoPushNotificationApiRestClient(expoRestTemplate, expoProperties);
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_post_request_with_bearer_token_to_the_send_path() {
        ExpoPushNotificationRequest request = new ExpoPushNotificationRequest();
        request.setTo("expo-token");
        when(expoProperties.getToken()).thenReturn("secret");

        expoPushNotificationApiRestClient.sendPushNotification(request);

        ArgumentCaptor<HttpEntity<ExpoPushNotificationRequest>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(expoRestTemplate).exchange(eq("/v2/push/send?useFcmV1=true"), eq(HttpMethod.POST), captor.capture(), eq(ExpoPushNotificationResponse.class));
        assertThat(captor.getValue().getBody()).isSameAs(request);
        assertThat(captor.getValue().getHeaders().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer secret");
    }
}
