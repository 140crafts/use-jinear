package co.jinear.core.controller.material;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class MaterialMediaControllerIT extends BaseIT {

    private static final String MATERIAL_MEDIA_URL = "/v1/material/media/{materialId}";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String REPORT_FILE_ID = "it-material-report";
    private static final String PROJECTS_FOLDER_ID = "it-material-projects";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Test
    void should_refuse_download_of_members_only_file_for_account_outside_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(MATERIAL_MEDIA_URL, REPORT_FILE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_download_of_members_only_file_without_session() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(MATERIAL_MEDIA_URL, REPORT_FILE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_material_is_a_folder() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(MATERIAL_MEDIA_URL, PROJECTS_FOLDER_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_material_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(MATERIAL_MEDIA_URL, "it-material-missing")
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }
}
