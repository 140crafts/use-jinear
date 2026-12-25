package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.repository.material.MaterialRepository;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class MaterialAccessValidationServiceTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String OWNER_ACCOUNT_ID = "owner";
    private static final String MEMBER_ACCOUNT_ID = "member";
    private static final String ADMIN_ACCOUNT_ID = "admin";

    @Mock
    private MaterialRepository materialRepository;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private MaterialAccessService materialAccessService;

    private MaterialAccessValidationService materialAccessValidationService;

    @BeforeEach
    void setUp() {
        materialAccessValidationService = new MaterialAccessValidationService(
                materialRepository,
                materialRetrieveService,
                workspaceValidator,
                materialAccessService
        );
    }

    @Test
    void should_accept_ownership_when_account_owns_the_material() {
        when(materialRepository.existsByWorkspaceIdAndMaterialIdAndOwnerIdAndPassiveIdIsNull(WORKSPACE_ID, MATERIAL_ID, OWNER_ACCOUNT_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateOwnership(WORKSPACE_ID, MATERIAL_ID, OWNER_ACCOUNT_ID))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_account_does_not_own_the_material() {
        when(materialRepository.existsByWorkspaceIdAndMaterialIdAndOwnerIdAndPassiveIdIsNull(WORKSPACE_ID, MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateOwnership(WORKSPACE_ID, MATERIAL_ID, MEMBER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_material_that_is_in_the_workspace() {
        when(materialRetrieveService.existsByMaterialIdAndWorkspaceId(MATERIAL_ID, WORKSPACE_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateMaterialIsInWorkspace(MATERIAL_ID, WORKSPACE_ID))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_material_is_not_in_the_workspace() {
        when(materialRetrieveService.existsByMaterialIdAndWorkspaceId(MATERIAL_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialIsInWorkspace(MATERIAL_ID, WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_change_access_of_the_material_owner() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(workspaceValidator.isWorkspaceAdminOrOwner(OWNER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatCode(() -> materialAccessValidationService.validateMaterialChangeAccess(OWNER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_accept_change_access_of_a_workspace_admin() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ADMIN_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateMaterialChangeAccess(ADMIN_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_member_changes_a_material_of_another_account() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.WORKSPACE_MEMBERS);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialChangeAccess(MEMBER_ACCOUNT_ID, materialDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_retrieve_material_before_validating_change_access_by_id() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialChangeAccess(MEMBER_ACCOUNT_ID, MATERIAL_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_account_is_the_material_owner() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.GRAINED);

        assertThatThrownBy(() -> materialAccessValidationService.validateAccountIsNotMaterialOwner(OWNER_ACCOUNT_ID, materialDto))
                .isInstanceOf(NotValidException.class);
    }

    @Test
    void should_accept_account_that_is_not_the_material_owner() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.GRAINED);

        assertThatCode(() -> materialAccessValidationService.validateAccountIsNotMaterialOwner(MEMBER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_accept_an_account_that_is_a_member_of_the_material_workspace() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.GRAINED);
        when(workspaceValidator.isAccountWorkspaceMember(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateAccountIsMaterialWorkspaceMember(MEMBER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_account_is_not_a_member_of_the_material_workspace() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.GRAINED);
        when(workspaceValidator.isAccountWorkspaceMember("outsider", WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateAccountIsMaterialWorkspaceMember("outsider", materialDto))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.material.access-account-not-a-member");
    }

    @Test
    void should_accept_read_access_to_a_material_shared_with_anyone_with_link() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.ANYONE_WITH_LINK);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatCode(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_accept_read_access_to_a_grained_material_when_account_has_access() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.GRAINED);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(materialAccessService.hasAccess(MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_account_has_no_access_to_a_grained_material() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.GRAINED);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(materialAccessService.hasAccess(MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_read_access_to_a_workspace_members_material_for_a_member() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.WORKSPACE_MEMBERS);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(workspaceValidator.isAccountWorkspaceMember(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_non_member_reads_a_workspace_members_material() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.WORKSPACE_MEMBERS);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(workspaceValidator.isAccountWorkspaceMember(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_read_access_to_an_owner_only_material_for_the_owner() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(workspaceValidator.isWorkspaceAdminOrOwner(OWNER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatCode(() -> materialAccessValidationService.validateMaterialReadAccess(OWNER_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_member_reads_an_owner_only_material_of_another_account() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_read_access_to_an_owner_only_material_for_a_workspace_admin() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ADMIN_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);

        assertThatCode(() -> materialAccessValidationService.validateMaterialReadAccess(ADMIN_ACCOUNT_ID, materialDto))
                .doesNotThrowAnyException();
    }

    @Test
    void should_retrieve_material_before_validating_read_access_by_id() {
        MaterialDto materialDto = buildMaterial(MaterialAccessType.OWNER_ONLY);
        when(materialRetrieveService.retrieve(MATERIAL_ID)).thenReturn(materialDto);
        when(workspaceValidator.isWorkspaceAdminOrOwner(MEMBER_ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> materialAccessValidationService.validateMaterialReadAccess(MEMBER_ACCOUNT_ID, MATERIAL_ID))
                .isInstanceOf(NoAccessException.class);
    }

    private MaterialDto buildMaterial(MaterialAccessType accessType) {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        materialDto.setOwnerId(OWNER_ACCOUNT_ID);
        materialDto.setMaterialAccessType(accessType);
        return materialDto;
    }
}
