package co.jinear.core.controller.account;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.util.MultiValueMap;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class AccountMediaControllerIT extends BaseIT {

    private static final String PROFILE_PICTURE_URL = "/v1/account/media/profile-picture";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String IMAGE_TYPE_OR_SIZE_NOT_VALID_ERROR_CODE = "11007";
    private static final String UNKNOWN_ERROR_CODE = "99999";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_refuse_profile_picture_change_without_session() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody(MediaType.IMAGE_PNG);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(PROFILE_PICTURE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_store_no_media_row_when_the_file_storage_refuses_the_picture() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody(MediaType.IMAGE_PNG);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROFILE_PICTURE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        Integer mediaRowCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM media WHERE related_object_id = ?", Integer.class, MEMBER_ACCOUNT_ID);
        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
        assertThat(mediaRowCount).isZero();
    }

    @Test
    void should_refuse_profile_picture_change_when_file_is_not_an_image() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody(MediaType.TEXT_PLAIN);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROFILE_PICTURE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(IMAGE_TYPE_OR_SIZE_NOT_VALID_ERROR_CODE);
    }

    private MultiValueMap<String, HttpEntity<?>> buildMultipartBody(MediaType contentType) {
        byte[] content = "not-an-image".getBytes(StandardCharsets.UTF_8);
        ByteArrayResource resource = new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return "picture.png";
            }
        };
        MultipartBodyBuilder multipartBodyBuilder = new MultipartBodyBuilder();
        multipartBodyBuilder.part("file", resource, contentType);
        return multipartBodyBuilder.build();
    }
}
