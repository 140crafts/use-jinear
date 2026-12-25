package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class MaterialActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MATERIAL_ID = "material-1";
    private static final String PARENT_MATERIAL_ID = "material-parent";
    private static final String NEW_PARENT_MATERIAL_ID = "material-new-parent";
    private static final String MEMBER_ACCOUNT_ID = "account-2";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private MaterialActivityService materialActivityService;

    @BeforeEach
    void setUp() {
        materialActivityService = new MaterialActivityService(workspaceActivityService);
    }

    @Test
    void should_create_material_folder_initialized_activity_with_name_as_new_state() {
        MaterialDto materialDto = buildMaterial("Designs");

        materialActivityService.initializeMaterialFolderInitializedActivity(PERFORMED_BY, SESSION_ID, materialDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_FOLDER_INITIALIZED, MATERIAL_ID, null, "Designs");
    }

    @Test
    void should_create_material_file_upload_completed_activity_with_name_as_new_state() {
        MaterialDto materialDto = buildMaterial("report.pdf");

        materialActivityService.initializeMaterialFileUploadCompletedActivity(PERFORMED_BY, SESSION_ID, materialDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_FILE_UPLOAD_COMPLETED, MATERIAL_ID, null, "report.pdf");
    }

    @Test
    void should_create_material_name_changed_activity_with_old_and_new_name() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");

        materialActivityService.initializeMaterialNameChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, "final-report.pdf");

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_NAME_CHANGED, MATERIAL_ID, "report.pdf", "final-report.pdf");
    }

    @Test
    void should_not_create_material_name_changed_activity_when_name_is_the_same() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");

        materialActivityService.initializeMaterialNameChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, "report.pdf");

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_material_parent_material_changed_activity_with_old_and_new_parent_material_ids() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");
        materialDtoBeforeChange.setParentMaterialId(PARENT_MATERIAL_ID);

        materialActivityService.initializeMaterialParentMaterialChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, NEW_PARENT_MATERIAL_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_PARENT_MATERIAL_CHANGED, MATERIAL_ID, PARENT_MATERIAL_ID, NEW_PARENT_MATERIAL_ID);
    }

    @Test
    void should_create_material_parent_material_changed_activity_without_new_state_when_material_is_moved_to_the_root() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");
        materialDtoBeforeChange.setParentMaterialId(PARENT_MATERIAL_ID);

        materialActivityService.initializeMaterialParentMaterialChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, null);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_PARENT_MATERIAL_CHANGED, MATERIAL_ID, PARENT_MATERIAL_ID, null);
    }

    @Test
    void should_not_create_material_parent_material_changed_activity_when_parent_material_is_the_same() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");
        materialDtoBeforeChange.setParentMaterialId(PARENT_MATERIAL_ID);

        materialActivityService.initializeMaterialParentMaterialChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, PARENT_MATERIAL_ID);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_material_access_type_changed_activity_with_old_and_new_access_type_names() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");
        materialDtoBeforeChange.setMaterialAccessType(MaterialAccessType.OWNER_ONLY);

        materialActivityService.initializeMaterialAccessTypeChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, MaterialAccessType.WORKSPACE_MEMBERS);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_ACCESS_TYPE_CHANGED, MATERIAL_ID, "OWNER_ONLY", "WORKSPACE_MEMBERS");
    }

    @Test
    void should_not_create_material_access_type_changed_activity_when_access_type_is_the_same() {
        MaterialDto materialDtoBeforeChange = buildMaterial("report.pdf");
        materialDtoBeforeChange.setMaterialAccessType(MaterialAccessType.GRAINED);

        materialActivityService.initializeMaterialAccessTypeChangedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeChange, MaterialAccessType.GRAINED);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_material_deleted_activity_with_name_as_old_state() {
        MaterialDto materialDtoBeforeDelete = buildMaterial("report.pdf");

        materialActivityService.initializeMaterialDeletedActivity(PERFORMED_BY, SESSION_ID, materialDtoBeforeDelete);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_DELETED, MATERIAL_ID, "report.pdf", null);
    }

    @Test
    void should_create_material_access_given_activity_related_to_the_account() {
        MaterialDto materialDto = buildMaterial("report.pdf");

        materialActivityService.initializeMaterialAccessGivenActivity(PERFORMED_BY, SESSION_ID, materialDto, MEMBER_ACCOUNT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_ACCESS_GIVEN, MEMBER_ACCOUNT_ID, null, null);
    }

    @Test
    void should_create_material_access_revoked_activity_related_to_the_account() {
        MaterialDto materialDto = buildMaterial("report.pdf");

        materialActivityService.initializeMaterialAccessRevokedActivity(PERFORMED_BY, SESSION_ID, materialDto, MEMBER_ACCOUNT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertMaterialActivity(workspaceActivityCreateVo, WorkspaceActivityType.MATERIAL_ACCESS_REVOKED, MEMBER_ACCOUNT_ID, null, null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertMaterialActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String relatedObjectId, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(relatedObjectId);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getNotebookId()).isNull();
        assertThat(workspaceActivityCreateVo.getNoteId()).isNull();
    }

    private MaterialDto buildMaterial(String name) {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        materialDto.setName(name);
        return materialDto;
    }
}
