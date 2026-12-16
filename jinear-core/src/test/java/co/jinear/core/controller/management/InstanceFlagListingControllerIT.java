package co.jinear.core.controller.management;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.management.InstanceFlagListingResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceFlagListingControllerIT extends BaseIT {

    private static final String INSTANCE_FLAG_LIST_URL = "/v1/instance-flag/list";

    @Test
    void should_retrieve_instance_flags_without_session() {
        EntityExchangeResult<InstanceFlagListingResponse> result = restTestClient.get()
                .uri(INSTANCE_FLAG_LIST_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(InstanceFlagListingResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody()).isNotNull();
    }
}
