package co.jinear.core.controller.richtext;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
class RichTextImageControllerIT extends BaseIT {

    private static final String RICH_TEXT_IMAGE_UPLOAD_URL = "/v1/rich-text/image/{workspaceId}/upload";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String WORKSPACE_EXCEEDS_TIER_LIMITS_ERROR_CODE = "14100";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String WORKSPACE_MEDIA_COUNT_SQL = "SELECT COUNT(*) FROM media WHERE owner_id = ?";
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RestTestClient multipartRestTestClient;

    @BeforeEach
    void initializeMultipartRestTestClient() {
        multipartRestTestClient = restTestClient.mutate()
                .configureMessageConverters(HttpMessageConverters.ClientBuilder::registerDefaults)
                .build();
    }

    @Test
    void should_refuse_image_upload_when_workspace_is_on_basic_tier() {
        MultiValueMap<String, Object> body = buildImageBody();

        EntityExchangeResult<BaseResponse> result = multipartRestTestClient.post()
                .uri(RICH_TEXT_IMAGE_UPLOAD_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(WORKSPACE_EXCEEDS_TIER_LIMITS_ERROR_CODE);
    }

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_file_upload_access_add.sql")
    void should_refuse_image_upload_for_account_outside_workspace() {
        MultiValueMap<String, Object> body = buildImageBody();

        EntityExchangeResult<BaseResponse> result = multipartRestTestClient.post()
                .uri(RICH_TEXT_IMAGE_UPLOAD_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
        Integer mediaCount = jdbcTemplate.queryForObject(WORKSPACE_MEDIA_COUNT_SQL, Integer.class, WORKSPACE_ID);
        assertThat(mediaCount).isZero();
    }

    @Test
    void should_refuse_image_upload_without_session() {
        MultiValueMap<String, Object> body = buildImageBody();

        EntityExchangeResult<Void> result = multipartRestTestClient.post()
                .uri(RICH_TEXT_IMAGE_UPLOAD_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private MultiValueMap<String, Object> buildImageBody() {
        ByteArrayResource image = new ByteArrayResource(PNG_SIGNATURE) {
            @Override
            public String getFilename() {
                return "diagram.png";
            }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", image);
        return body;
    }
}
