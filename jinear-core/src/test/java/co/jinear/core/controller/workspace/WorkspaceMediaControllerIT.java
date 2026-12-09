package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.workspace.WorkspaceMediaUsageDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.workspace.WorkspaceMediaLimitResponse;
import org.junit.jupiter.api.Disabled;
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
class WorkspaceMediaControllerIT extends BaseIT {

    private static final String WORKSPACE_MEDIA_BASE_URL = "/v1/workspace/media";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String UNKNOWN_ERROR_CODE = "99999";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final Long BASIC_STORAGE_LIMIT = 1024L;
    private static final Long PRO_STORAGE_LIMIT = 204800L;

    @Test
    void should_retrieve_media_limits_of_basic_workspace() {
        EntityExchangeResult<WorkspaceMediaLimitResponse> result = restTestClient.get()
                .uri(WORKSPACE_MEDIA_BASE_URL + "/{workspaceId}/limits", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(WorkspaceMediaLimitResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        WorkspaceMediaUsageDto workspaceMediaUsageDto = result.getResponseBody().getWorkspaceMediaUsageDto();
        assertThat(workspaceMediaUsageDto.getStorageLimit()).isEqualTo(BASIC_STORAGE_LIMIT);
        assertThat(workspaceMediaUsageDto.getCurrentTotal()).isZero();
        assertThat(workspaceMediaUsageDto.getNextTier()).isEqualTo(WorkspaceTier.PRO);
        assertThat(workspaceMediaUsageDto.getNextTierStorageLimit()).isEqualTo(PRO_STORAGE_LIMIT);
    }

    @Test
    void should_refuse_media_limits_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(WORKSPACE_MEDIA_BASE_URL + "/{workspaceId}/limits", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_refuse_profile_picture_change_when_account_is_not_workspace_admin_or_owner() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_MEDIA_BASE_URL + "/{workspaceId}/profile-picture", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
    }

    @Test
    @Disabled("JIN-642")
    void should_refuse_media_limits_for_account_outside_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(WORKSPACE_MEDIA_BASE_URL + "/{workspaceId}/limits", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_profile_picture_change_for_account_outside_workspace() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(WORKSPACE_MEDIA_BASE_URL + "/{workspaceId}/profile-picture", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(UNKNOWN_ERROR_CODE);
    }

    @Test
    void should_refuse_profile_picture_change_without_session() {
        MultiValueMap<String, HttpEntity<?>> multipartBody = buildMultipartBody();

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(WORKSPACE_MEDIA_BASE_URL + "/{workspaceId}/profile-picture", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .headers(headers -> headers.remove(HttpHeaders.CONTENT_TYPE))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(multipartBody)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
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
