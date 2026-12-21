package co.jinear.core.controller.material;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.material.MaterialSearchContentFilterType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.request.material.MaterialSearchRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.media.MediaRetrieveService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class MaterialListingControllerIT extends BaseIT {

    private static final String MATERIAL_SEARCH_URL = "/v1/material/list/search";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String NOTIFY_UPLOAD_URL = "/v1/material/operation/workspace/{workspaceId}/file/upload-url/notify/{materialId}";
    private static final String DRAFT_FILE_ID = "it-material-draft";
    private static final String DRAFT_MEDIA_ID = "it-media-draft";
    private static final String OUTSIDER_FOLDER_ID = "it-material-outsider";
    private static final String CONTENT_MATERIAL_IDS_PATH = "$.data.content.content[*].materialId";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String NO_ACCESS_ERROR_CODE = "002";

    @MockitoSpyBean
    private MediaRetrieveService mediaRetrieveService;

    @Test
    void should_retrieve_root_materials_with_folders_first_and_newest_first_for_workspace_owner() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);

        EntityExchangeResult<JsonNode> result = search(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> materialIds = JsonPath.read(result.getResponseBody().toString(), CONTENT_MATERIAL_IDS_PATH);
        assertThat(materialIds).containsExactly("it-material-member-folder", "it-material-restricted", "it-material-shared", "it-material-projects");
        assertThat(result.getResponseBody().toString()).doesNotContain("\"container\"");
    }

    @Test
    void should_retrieve_only_root_materials_the_member_can_read() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);

        EntityExchangeResult<JsonNode> result = search(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> materialIds = JsonPath.read(result.getResponseBody().toString(), CONTENT_MATERIAL_IDS_PATH);
        assertThat(materialIds).containsExactly("it-material-member-folder", "it-material-shared", "it-material-projects");
    }

    @Test
    void should_show_file_in_listing_after_its_upload_is_completed() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setMaterialType(MaterialType.FILE);
        doReturn(true).when(mediaRetrieveService).checkMediaFileExistsInStorage(DRAFT_MEDIA_ID);

        EntityExchangeResult<JsonNode> beforeResult = search(MEMBER_ACCOUNT_ID, request);
        EntityExchangeResult<BaseResponse> notifyResult = restTestClient.post()
                .uri(NOTIFY_UPLOAD_URL, WORKSPACE_ID, DRAFT_FILE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<JsonNode> afterResult = search(MEMBER_ACCOUNT_ID, request);

        List<String> materialIdsBefore = JsonPath.read(beforeResult.getResponseBody().toString(), CONTENT_MATERIAL_IDS_PATH);
        List<String> materialIdsAfter = JsonPath.read(afterResult.getResponseBody().toString(), CONTENT_MATERIAL_IDS_PATH);
        assertThat(materialIdsBefore).isEmpty();
        assertThat(notifyResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(materialIdsAfter).containsExactly(DRAFT_FILE_ID);
    }

    @Test
    void should_retrieve_only_documents_when_document_content_filter_is_selected() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setMaterialSearchContentFilterType(MaterialSearchContentFilterType.DOC);

        EntityExchangeResult<JsonNode> result = search(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> materialIds = JsonPath.read(result.getResponseBody().toString(), CONTENT_MATERIAL_IDS_PATH);
        assertThat(materialIds).containsExactly("it-material-report");
    }

    @Test
    void should_refuse_listing_when_account_is_not_in_workspace() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(MATERIAL_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_listing_when_parent_folder_is_in_another_workspace() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setParentMaterialId(OUTSIDER_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(MATERIAL_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_listing_when_workspace_id_is_missing() {
        MaterialSearchRequest request = new MaterialSearchRequest();

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(MATERIAL_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_listing_without_session() {
        MaterialSearchRequest request = new MaterialSearchRequest();
        request.setWorkspaceId(WORKSPACE_ID);

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(MATERIAL_SEARCH_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private EntityExchangeResult<JsonNode> search(String accountId, MaterialSearchRequest request) {
        return restTestClient.post()
                .uri(MATERIAL_SEARCH_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }
}
