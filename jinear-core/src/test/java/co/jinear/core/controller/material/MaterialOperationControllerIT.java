package co.jinear.core.controller.material;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.request.material.MaterialInitializeFileUploadRequest;
import co.jinear.core.model.request.material.MaterialInitializeFolderRequest;
import co.jinear.core.model.request.material.MaterialMoveRequest;
import co.jinear.core.model.request.material.MaterialRenameRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.material.MaterialRetrieveResponse;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/material_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/material_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class MaterialOperationControllerIT extends BaseIT {

    private static final String OPERATION_BASE_URL = "/v1/material/operation";
    private static final String FOLDER_URL = OPERATION_BASE_URL + "/workspace/{workspaceId}/folder";
    private static final String UPLOAD_URL = OPERATION_BASE_URL + "/workspace/{workspaceId}/file/upload-url";
    private static final String NOTIFY_UPLOAD_URL = OPERATION_BASE_URL + "/workspace/{workspaceId}/file/upload-url/notify/{materialId}";
    private static final String ACCESS_TYPE_URL = OPERATION_BASE_URL + "/{materialId}/access-type/{accessType}";
    private static final String DELETE_URL = OPERATION_BASE_URL + "/{materialId}/permanent";
    private static final String MATERIAL_URL = "/v1/material/{materialId}";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECTS_FOLDER_ID = "it-material-projects";
    private static final String DESIGNS_FOLDER_ID = "it-material-designs";
    private static final String REPORT_FILE_ID = "it-material-report";
    private static final String PRIVATE_NOTES_FOLDER_ID = "it-material-private-notes";
    private static final String SHARED_FOLDER_ID = "it-material-shared";
    private static final String MEMBER_FOLDER_ID = "it-material-member-folder";
    private static final String DRAFT_FILE_ID = "it-material-draft";
    private static final String OUTSIDER_FOLDER_ID = "it-material-outsider";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String STORAGE_LIMIT_REACHED_ERROR_CODE = "14006";
    private static final String ANYONE_WITH_LINK_NOT_ALLOWED_ERROR_CODE = "14101";
    private static final String NO_ACCESS_ERROR_CODE = "002";
    private static final String NOT_FOUND_ERROR_CODE = "001";
    private static final String NOT_VALID_ERROR_CODE = "003";
    private static final String FILE_NOT_IN_STORAGE_ERROR_CODE = "11006";
    private static final String CANNOT_MOVE_INTO_ITSELF_ERROR_CODE = "14011";
    private static final String DRAFT_MEDIA_ID = "it-media-draft";
    private static final String MATERIAL_ACTIVITY_SQL = "select workspace_id, project_id, performed_by, performed_by_session_id, related_object_id, old_state, new_state from workspace_activity where material_id = ? and activity_type = ?";
    private static final String MATERIAL_ACTIVITY_TYPES_SQL = "select activity_type from workspace_activity where material_id = ?";
    private static final long FILE_SIZE_OVER_BASIC_STORAGE_LIMIT = 2L * 1024 * 1024 * 1024;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private MediaRetrieveService mediaRetrieveService;

    @Test
    void should_initialize_folder_in_workspace_root() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Invoices");
        request.setColor("1C7ED6");

        EntityExchangeResult<BaseResponse> result = initializeFolder(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<String> parentMaterialIds = jdbcTemplate.queryForList("select parent_material_id from material where name = 'Invoices' and workspace_id = ? and owner_id = ? and material_type = 1 and material_access_type = 0", String.class, WORKSPACE_ID, MEMBER_ACCOUNT_ID);
        assertThat(parentMaterialIds).hasSize(1);
        assertThat(parentMaterialIds.getFirst()).isNull();
        String materialId = jdbcTemplate.queryForObject("select material_id from material where name = 'Invoices' and workspace_id = ?", String.class, WORKSPACE_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, materialId, "MATERIAL_FOLDER_INITIALIZED");
        assertThat(activity)
                .containsEntry("workspace_id", WORKSPACE_ID)
                .containsEntry("project_id", null)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("performed_by_session_id", "session-of-" + MEMBER_ACCOUNT_ID)
                .containsEntry("related_object_id", materialId)
                .containsEntry("new_state", "Invoices");
    }

    @Test
    void should_initialize_folder_inside_parent_folder() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Contracts");
        request.setParentMaterialId(PROJECTS_FOLDER_ID);
        request.setMaterialAccessType(MaterialAccessType.WORKSPACE_MEMBERS);

        EntityExchangeResult<BaseResponse> result = initializeFolder(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<String> parentMaterialIds = jdbcTemplate.queryForList("select parent_material_id from material where name = 'Contracts' and material_access_type = 1", String.class);
        assertThat(parentMaterialIds).containsExactly(PROJECTS_FOLDER_ID);
    }

    @Test
    void should_give_owner_access_when_folder_is_initialized_as_grained() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Board");
        request.setMaterialAccessType(MaterialAccessType.GRAINED);

        EntityExchangeResult<BaseResponse> result = initializeFolder(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        List<String> accountIdsWithAccess = jdbcTemplate.queryForList("select ma.account_id from material_access ma join material m on m.material_id = ma.material_id where m.name = 'Board' and ma.passive_id is null", String.class);
        assertThat(accountIdsWithAccess).containsExactly(MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_refuse_folder_initialization_when_parent_is_a_file() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Inside a file");
        request.setParentMaterialId(REPORT_FILE_ID);

        EntityExchangeResult<BaseResponse> result = initializeFolder(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_folder_initialization_when_parent_is_in_another_workspace() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Cross workspace");
        request.setParentMaterialId(OUTSIDER_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = initializeFolder(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_VALID_ERROR_CODE);
    }

    @Test
    void should_refuse_folder_shared_with_anyone_with_link_in_basic_workspace() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Public");
        request.setMaterialAccessType(MaterialAccessType.ANYONE_WITH_LINK);

        EntityExchangeResult<BaseResponse> result = initializeFolder(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ANYONE_WITH_LINK_NOT_ALLOWED_ERROR_CODE);
    }

    @Test
    void should_refuse_folder_initialization_when_account_is_not_in_workspace() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Intruder");

        EntityExchangeResult<BaseResponse> result = initializeFolder(OUTSIDER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_folder_initialization_when_name_is_blank() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName(" ");

        EntityExchangeResult<BaseResponse> result = initializeFolder(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_folder_initialization_without_session() {
        MaterialInitializeFolderRequest request = new MaterialInitializeFolderRequest();
        request.setName("Anonymous");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(FOLDER_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_move_file_into_another_folder() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(REPORT_FILE_ID);
        request.setParentMaterialId(DESIGNS_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, REPORT_FILE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getParentMaterialId()).isEqualTo(DESIGNS_FOLDER_ID);
        Map<String, Object> activity = jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, REPORT_FILE_ID, "MATERIAL_PARENT_MATERIAL_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", PROJECTS_FOLDER_ID)
                .containsEntry("new_state", DESIGNS_FOLDER_ID);
    }

    @Test
    void should_move_folder_to_workspace_root_when_parent_is_not_given() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(DESIGNS_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, DESIGNS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getParentMaterialId()).isNull();
    }

    @Test
    void should_refuse_move_into_a_file() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(DESIGNS_FOLDER_ID);
        request.setParentMaterialId(REPORT_FILE_ID);

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, DESIGNS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_FOUND_ERROR_CODE);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getParentMaterialId()).isEqualTo(PROJECTS_FOLDER_ID);
    }

    @Test
    void should_refuse_move_of_a_folder_into_itself() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(PROJECTS_FOLDER_ID);
        request.setParentMaterialId(PROJECTS_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CANNOT_MOVE_INTO_ITSELF_ERROR_CODE);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getParentMaterialId()).isNull();
    }

    @Test
    void should_refuse_move_of_a_folder_into_a_folder_inside_it() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(PROJECTS_FOLDER_ID);
        request.setParentMaterialId(DESIGNS_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(CANNOT_MOVE_INTO_ITSELF_ERROR_CODE);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getParentMaterialId()).isNull();
        assertThat(jdbcTemplate.queryForList(MATERIAL_ACTIVITY_TYPES_SQL, String.class, PROJECTS_FOLDER_ID)).isEmpty();
    }

    @Test
    void should_refuse_move_into_a_folder_of_another_workspace() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(REPORT_FILE_ID);
        request.setParentMaterialId(OUTSIDER_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, REPORT_FILE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getParentMaterialId()).isEqualTo(PROJECTS_FOLDER_ID);
    }

    @Test
    void should_refuse_move_when_member_is_not_the_owner() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId(DESIGNS_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = move(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_move_when_material_id_is_blank() {
        MaterialMoveRequest request = new MaterialMoveRequest();
        request.setMaterialId("");

        EntityExchangeResult<BaseResponse> result = move(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_rename_material_of_the_member() {
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(MEMBER_FOLDER_ID);
        request.setNewName("Renamed folder");

        EntityExchangeResult<BaseResponse> result = rename(MEMBER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(MEMBER_ACCOUNT_ID, MEMBER_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getName()).isEqualTo("Renamed folder");
        Map<String, Object> activity = jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, MEMBER_FOLDER_ID, "MATERIAL_NAME_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("old_state", "Member folder")
                .containsEntry("new_state", "Renamed folder");
    }

    @Test
    void should_rename_material_of_another_member_when_account_is_workspace_owner() {
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(MEMBER_FOLDER_ID);
        request.setNewName("Renamed by owner");

        EntityExchangeResult<BaseResponse> result = rename(OWNER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, MEMBER_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getName()).isEqualTo("Renamed by owner");
    }

    @Test
    void should_refuse_rename_when_member_is_not_the_owner() {
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(PROJECTS_FOLDER_ID);
        request.setNewName("Taken over");

        EntityExchangeResult<BaseResponse> result = rename(MEMBER_ACCOUNT_ID, request);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getName()).isEqualTo("Projects");
    }

    @Test
    void should_refuse_rename_when_new_name_is_blank() {
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(PROJECTS_FOLDER_ID);
        request.setNewName("");

        EntityExchangeResult<BaseResponse> result = rename(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_refuse_rename_when_account_is_not_in_workspace() {
        MaterialRenameRequest request = new MaterialRenameRequest();
        request.setMaterialId(PROJECTS_FOLDER_ID);
        request.setNewName("Intruder");

        EntityExchangeResult<BaseResponse> result = rename(OUTSIDER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_delete_folder_with_everything_inside_it() {
        EntityExchangeResult<BaseResponse> result = delete(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activeMaterialIds = jdbcTemplate.queryForList("select material_id from material where material_id in ('it-material-projects', 'it-material-designs', 'it-material-report', 'it-material-private-notes') and passive_id is null", String.class);
        assertThat(activeMaterialIds).isEmpty();
        EntityExchangeResult<BaseResponse> retrieveResult = restTestClient.get()
                .uri(MATERIAL_URL, REPORT_FILE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        assertThat(retrieveResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        Map<String, Object> activity = jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, PROJECTS_FOLDER_ID, "MATERIAL_DELETED");
        assertThat(activity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "Projects");
        assertThat(jdbcTemplate.queryForList(MATERIAL_ACTIVITY_TYPES_SQL, String.class, REPORT_FILE_ID)).isEmpty();
    }

    @Test
    void should_keep_other_materials_when_a_folder_is_deleted() {
        EntityExchangeResult<BaseResponse> result = delete(MEMBER_ACCOUNT_ID, MEMBER_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> activeMaterialIds = jdbcTemplate.queryForList("select material_id from material where material_id in ('it-material-member-folder', 'it-material-projects') and passive_id is null", String.class);
        assertThat(activeMaterialIds).containsExactly(PROJECTS_FOLDER_ID);
    }

    @Test
    void should_refuse_delete_when_member_is_not_the_owner() {
        EntityExchangeResult<BaseResponse> result = delete(MEMBER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        Integer activeCount = jdbcTemplate.queryForObject("select count(*) from material where material_id = 'it-material-projects' and passive_id is null", Integer.class);
        assertThat(activeCount).isEqualTo(1);
    }

    @Test
    void should_change_access_type_to_grained_and_give_owner_access() {
        EntityExchangeResult<BaseResponse> result = updateAccessType(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID, MaterialAccessType.GRAINED);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getMaterialAccessType()).isEqualTo(MaterialAccessType.GRAINED);
        List<String> accountIdsWithAccess = jdbcTemplate.queryForList("select account_id from material_access where material_id = 'it-material-projects' and passive_id is null", String.class);
        assertThat(accountIdsWithAccess).containsExactly(OWNER_ACCOUNT_ID);
        assertThat(jdbcTemplate.queryForList(MATERIAL_ACTIVITY_TYPES_SQL, String.class, PROJECTS_FOLDER_ID)).containsExactly("MATERIAL_ACCESS_TYPE_CHANGED");
        Map<String, Object> activity = jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, PROJECTS_FOLDER_ID, "MATERIAL_ACCESS_TYPE_CHANGED");
        assertThat(activity)
                .containsEntry("performed_by", OWNER_ACCOUNT_ID)
                .containsEntry("old_state", "WORKSPACE_MEMBERS")
                .containsEntry("new_state", "GRAINED");
    }

    @Test
    void should_revoke_every_grained_access_when_access_type_changes_from_grained() {
        EntityExchangeResult<BaseResponse> result = updateAccessType(OWNER_ACCOUNT_ID, SHARED_FOLDER_ID, MaterialAccessType.WORKSPACE_MEMBERS);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(MEMBER_ACCOUNT_ID, SHARED_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
        Integer activeAccessCount = jdbcTemplate.queryForObject("select count(*) from material_access where material_id = 'it-material-shared' and passive_id is null", Integer.class);
        assertThat(activeAccessCount).isZero();
    }

    @Test
    void should_refuse_access_type_anyone_with_link_in_basic_workspace() {
        EntityExchangeResult<BaseResponse> result = updateAccessType(OWNER_ACCOUNT_ID, REPORT_FILE_ID, MaterialAccessType.ANYONE_WITH_LINK);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ANYONE_WITH_LINK_NOT_ALLOWED_ERROR_CODE);
    }

    @Test
    void should_refuse_access_type_change_when_member_is_not_the_owner() {
        EntityExchangeResult<BaseResponse> result = updateAccessType(MEMBER_ACCOUNT_ID, PROJECTS_FOLDER_ID, MaterialAccessType.OWNER_ONLY);
        EntityExchangeResult<MaterialRetrieveResponse> retrieveResult = retrieve(OWNER_ACCOUNT_ID, PROJECTS_FOLDER_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(retrieveResult.getResponseBody().getMaterialDto().getMaterialAccessType()).isEqualTo(MaterialAccessType.WORKSPACE_MEMBERS);
    }

    @Test
    void should_refuse_upload_when_storage_limit_of_workspace_is_exceeded() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("huge.zip");
        request.setFileSize(FILE_SIZE_OVER_BASIC_STORAGE_LIMIT);

        EntityExchangeResult<BaseResponse> result = initializeUpload(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(STORAGE_LIMIT_REACHED_ERROR_CODE);
    }

    @Test
    void should_refuse_upload_shared_with_anyone_with_link_in_basic_workspace() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("public.pdf");
        request.setFileSize(1024L);
        request.setMaterialAccessType(MaterialAccessType.ANYONE_WITH_LINK);

        EntityExchangeResult<BaseResponse> result = initializeUpload(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ANYONE_WITH_LINK_NOT_ALLOWED_ERROR_CODE);
    }

    @Test
    void should_refuse_upload_into_folder_the_member_cannot_read() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("note.txt");
        request.setFileSize(1024L);
        request.setParentMaterialId(PRIVATE_NOTES_FOLDER_ID);

        EntityExchangeResult<BaseResponse> result = initializeUpload(MEMBER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
    }

    @Test
    void should_refuse_upload_when_account_is_not_in_workspace() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("note.txt");
        request.setFileSize(1024L);

        EntityExchangeResult<BaseResponse> result = initializeUpload(OUTSIDER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_upload_when_file_size_is_missing() {
        MaterialInitializeFileUploadRequest request = new MaterialInitializeFileUploadRequest();
        request.setName("note.txt");

        EntityExchangeResult<BaseResponse> result = initializeUpload(OWNER_ACCOUNT_ID, request);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_mark_media_of_uploaded_file_as_completed() {
        doReturn(true).when(mediaRetrieveService).checkMediaFileExistsInStorage(DRAFT_MEDIA_ID);

        EntityExchangeResult<BaseResponse> result = notifyUploaded(MEMBER_ACCOUNT_ID, DRAFT_FILE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer uploadStatus = jdbcTemplate.queryForObject("select upload_status from media where media_id = 'it-media-draft'", Integer.class);
        assertThat(uploadStatus).isEqualTo(1);
        Map<String, Object> activity = jdbcTemplate.queryForMap(MATERIAL_ACTIVITY_SQL, DRAFT_FILE_ID, "MATERIAL_FILE_UPLOAD_COMPLETED");
        assertThat(activity)
                .containsEntry("performed_by", MEMBER_ACCOUNT_ID)
                .containsEntry("new_state", "draft.txt");
    }

    @Test
    void should_write_one_upload_completed_activity_when_upload_notification_is_sent_twice() {
        doReturn(true).when(mediaRetrieveService).checkMediaFileExistsInStorage(DRAFT_MEDIA_ID);

        EntityExchangeResult<BaseResponse> firstResult = notifyUploaded(MEMBER_ACCOUNT_ID, DRAFT_FILE_ID);
        EntityExchangeResult<BaseResponse> secondResult = notifyUploaded(MEMBER_ACCOUNT_ID, DRAFT_FILE_ID);

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(secondResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(jdbcTemplate.queryForList(MATERIAL_ACTIVITY_TYPES_SQL, String.class, DRAFT_FILE_ID)).containsExactly("MATERIAL_FILE_UPLOAD_COMPLETED");
    }

    @Test
    void should_refuse_upload_notification_when_file_is_not_in_storage() {
        doReturn(false).when(mediaRetrieveService).checkMediaFileExistsInStorage(DRAFT_MEDIA_ID);

        EntityExchangeResult<BaseResponse> result = notifyUploaded(MEMBER_ACCOUNT_ID, DRAFT_FILE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(FILE_NOT_IN_STORAGE_ERROR_CODE);
        Integer uploadStatus = jdbcTemplate.queryForObject("select upload_status from media where media_id = 'it-media-draft'", Integer.class);
        assertThat(uploadStatus).isZero();
    }

    @Test
    void should_refuse_upload_notification_when_account_is_not_the_file_owner() {
        EntityExchangeResult<BaseResponse> result = notifyUploaded(OWNER_ACCOUNT_ID, DRAFT_FILE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NO_ACCESS_ERROR_CODE);
        Integer uploadStatus = jdbcTemplate.queryForObject("select upload_status from media where media_id = 'it-media-draft'", Integer.class);
        assertThat(uploadStatus).isZero();
    }

    @Test
    void should_refuse_upload_notification_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = notifyUploaded(OUTSIDER_ACCOUNT_ID, DRAFT_FILE_ID);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    private EntityExchangeResult<BaseResponse> initializeFolder(String accountId, MaterialInitializeFolderRequest request) {
        return restTestClient.post()
                .uri(FOLDER_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> move(String accountId, MaterialMoveRequest request) {
        return restTestClient.put()
                .uri(OPERATION_BASE_URL + "/move")
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> rename(String accountId, MaterialRenameRequest request) {
        return restTestClient.put()
                .uri(OPERATION_BASE_URL + "/rename")
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> delete(String accountId, String materialId) {
        return restTestClient.delete()
                .uri(DELETE_URL, materialId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> updateAccessType(String accountId, String materialId, MaterialAccessType materialAccessType) {
        return restTestClient.put()
                .uri(ACCESS_TYPE_URL, materialId, materialAccessType)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> initializeUpload(String accountId, MaterialInitializeFileUploadRequest request) {
        return restTestClient.post()
                .uri(UPLOAD_URL, WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<BaseResponse> notifyUploaded(String accountId, String materialId) {
        return restTestClient.post()
                .uri(NOTIFY_UPLOAD_URL, WORKSPACE_ID, materialId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<MaterialRetrieveResponse> retrieve(String accountId, String materialId) {
        return restTestClient.get()
                .uri(MATERIAL_URL, materialId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .expectBody(MaterialRetrieveResponse.class)
                .returnResult();
    }
}
