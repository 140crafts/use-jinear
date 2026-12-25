package co.jinear.core.controller.project;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.util.MultiValueMap;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class ProjectMediaControllerIT extends BaseIT {

    private static final String PROFILE_PICTURE_URL = "/v1/project/media/{projectId}/profile-picture";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String PROJECT_ID = "it-project";

    @Test
    void should_refuse_profile_picture_change_when_account_is_not_project_admin() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(PROFILE_PICTURE_URL, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_profile_picture_change_without_session() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody();

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(PROFILE_PICTURE_URL, PROJECT_ID)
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
    void should_accept_profile_picture_removal_when_project_has_no_profile_picture() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(PROFILE_PICTURE_URL, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_refuse_profile_picture_removal_when_account_is_not_project_admin() {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(PROFILE_PICTURE_URL, PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private MultiValueMap<String, HttpEntity<?>> buildMultipartBody() {
        byte[] content = "not-an-image".getBytes(StandardCharsets.UTF_8);
        ByteArrayResource resource = new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return "picture.png";
            }
        };
        MultipartBodyBuilder multipartBodyBuilder = new MultipartBodyBuilder();
        multipartBodyBuilder.part("file", resource, MediaType.IMAGE_PNG);
        return multipartBodyBuilder.build();
    }
}
