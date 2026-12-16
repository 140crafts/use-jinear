package co.jinear.core.controller;

import co.jinear.core.configuration.BaseIT;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

class DebugControllerIT extends BaseIT {

    private static final String DEBUG_URL = "/v1/debug";

    @Test
    void should_answer_ok_to_a_get_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(DEBUG_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_accept_a_multipart_file_without_session() {
        ByteArrayResource file = new ByteArrayResource("debug".getBytes()) {
            @Override
            public String getFilename() {
                return "debug.txt";
            }
        };
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", file);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(DEBUG_URL)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(parts)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }
}
