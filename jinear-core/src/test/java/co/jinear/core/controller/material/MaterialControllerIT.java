package co.jinear.core.controller.material;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.material.MaterialRetrieveResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class MaterialControllerIT extends BaseIT {

    private static final String MATERIAL_URL = "/v1/material/{materialId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String REPORT_FILE_ID = "it-material-report";
    private static final String PRIVATE_NOTES_FOLDER_ID = "it-material-private-notes";
    private static final String SHARED_FOLDER_ID = "it-material-shared";
    private static final String RESTRICTED_FOLDER_ID = "it-material-restricted";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";

    @Test
    void should_retrieve_file_with_its_media() {
        EntityExchangeResult<MaterialRetrieveResponse> result = retrieve(MEMBER_ACCOUNT_ID, REPORT_FILE_ID, MaterialRetrieveResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        MaterialDto materialDto = result.getResponseBody().getMaterialDto();
        assertThat(materialDto.getMaterialId()).isEqualTo(REPORT_FILE_ID);
        assertThat(materialDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(materialDto.getOwnerId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(materialDto.getParentMaterialId()).isEqualTo("it-material-projects");
        assertThat(materialDto.getName()).isEqualTo("report.pdf");
        assertThat(materialDto.getMaterialType()).isEqualTo(MaterialType.FILE);
        assertThat(materialDto.getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
        assertThat(materialDto.getMedia().getMediaId()).isEqualTo("it-media-report");
        assertThat(materialDto.getMedia().getSize()).isEqualTo(2048L);
        assertThat(materialDto.getMedia().getContentType()).isEqualTo("application/pdf");
    }

    @Test
    void should_retrieve_owner_only_folder_for_its_owner() {
        EntityExchangeResult<MaterialRetrieveResponse> result = retrieve(OWNER_ACCOUNT_ID, PRIVATE_NOTES_FOLDER_ID, MaterialRetrieveResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getMaterialDto().getName()).isEqualTo("Private notes");
    }

    @Test
    void should_retrieve_grained_folder_for_member_with_access() {
        EntityExchangeResult<MaterialRetrieveResponse> result = retrieve(MEMBER_ACCOUNT_ID, SHARED_FOLDER_ID, MaterialRetrieveResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getMaterialDto().getMaterialAccessType()).isEqualTo(MaterialAccessType.GRAINED);
    }

    @Test
    void should_refuse_retrieval_of_owner_only_folder_for_another_member() {
        EntityExchangeResult<BaseResponse> result = retrieve(MEMBER_ACCOUNT_ID, PRIVATE_NOTES_FOLDER_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_retrieval_of_grained_folder_for_member_without_access() {
        EntityExchangeResult<BaseResponse> result = retrieve(MEMBER_ACCOUNT_ID, RESTRICTED_FOLDER_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = retrieve(OUTSIDER_ACCOUNT_ID, REPORT_FILE_ID, BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_return_not_found_when_material_does_not_exist() {
        EntityExchangeResult<BaseResponse> result = retrieve(OWNER_ACCOUNT_ID, "it-material-missing", BaseResponse.class);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
    }

    @Test
    void should_refuse_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(MATERIAL_URL, REPORT_FILE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private <T> EntityExchangeResult<T> retrieve(String accountId, String materialId, Class<T> responseType) {
        return restTestClient.get()
                .uri(MATERIAL_URL, materialId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(responseType)
                .returnResult();
    }
}
