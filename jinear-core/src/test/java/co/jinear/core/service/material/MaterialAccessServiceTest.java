package co.jinear.core.service.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.material.MaterialAccessDtoConverter;
import co.jinear.core.model.dto.material.MaterialAccessDto;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.entity.material.MaterialAccess;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.repository.material.MaterialAccessRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialAccessServiceTest extends BaseTest {

    private static final String MATERIAL_ID = "material-1";
    private static final String OWNER_ACCOUNT_ID = "owner";
    private static final String MEMBER_ACCOUNT_ID = "member";
    private static final String PASSIVE_ID = "passive-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private MaterialLockService materialLockService;
    @Mock
    private MaterialAccessRepository materialAccessRepository;
    @Mock
    private MaterialAccessDtoConverter materialAccessDtoConverter;
    @Mock
    private MaterialActivityService materialActivityService;

    private MaterialAccessService materialAccessService;

    @BeforeEach
    void setUp() {
        materialAccessService = new MaterialAccessService(
                materialLockService,
                materialAccessRepository,
                materialAccessDtoConverter,
                materialActivityService
        );
    }

    @Test
    void should_retrieve_access_list_page_ordered_by_creation() {
        MaterialAccess materialAccess = new MaterialAccess();
        MaterialAccessDto materialAccessDto = new MaterialAccessDto();
        Pageable pageable = PageRequest.of(2, 1000);
        Page<MaterialAccess> accessPage = new PageImpl<>(List.of(materialAccess), pageable, 1);
        when(materialAccessRepository.findAllByMaterialIdAndPassiveIdIsNullOrderByCreatedDateAsc(MATERIAL_ID, pageable)).thenReturn(accessPage);
        when(materialAccessDtoConverter.map(materialAccess)).thenReturn(materialAccessDto);

        Page<MaterialAccessDto> result = materialAccessService.retrieveAccessList(MATERIAL_ID, 2);

        assertThat(result.getContent()).containsExactly(materialAccessDto);
    }

    @Test
    void should_store_access_row_under_lock_and_initialize_access_given_activity_when_account_has_no_access() {
        MaterialDto materialDto = buildMaterialDto();
        when(materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(false);

        materialAccessService.giveAccess(materialDto, MEMBER_ACCOUNT_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        ArgumentCaptor<MaterialAccess> captor = ArgumentCaptor.forClass(MaterialAccess.class);
        InOrder inOrder = inOrder(materialLockService, materialAccessRepository);
        inOrder.verify(materialLockService).lockMaterialForAccessUpdate(MATERIAL_ID);
        inOrder.verify(materialAccessRepository).existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, MEMBER_ACCOUNT_ID);
        inOrder.verify(materialAccessRepository).save(captor.capture());
        inOrder.verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
        assertThat(captor.getValue().getMaterialId()).isEqualTo(MATERIAL_ID);
        assertThat(captor.getValue().getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        verify(materialActivityService).initializeMaterialAccessGivenActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDto, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_not_duplicate_access_row_when_account_already_has_access() {
        MaterialDto materialDto = buildMaterialDto();
        when(materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(true);

        materialAccessService.giveAccess(materialDto, MEMBER_ACCOUNT_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(materialAccessRepository, never()).save(any(MaterialAccess.class));
        verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_unlock_material_when_saving_access_fails() {
        MaterialDto materialDto = buildMaterialDto();
        when(materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(false);
        doThrow(new IllegalStateException("save failed")).when(materialAccessRepository).save(any(MaterialAccess.class));

        assertThatThrownBy(() -> materialAccessService.giveAccess(materialDto, MEMBER_ACCOUNT_ID, OWNER_ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_store_owner_access_row_without_activity_when_access_type_is_grained() {
        materialAccessService.giveOwnerAccessIfGrained(MATERIAL_ID, OWNER_ACCOUNT_ID, MaterialAccessType.GRAINED);

        ArgumentCaptor<MaterialAccess> captor = ArgumentCaptor.forClass(MaterialAccess.class);
        verify(materialAccessRepository).save(captor.capture());
        assertThat(captor.getValue().getAccountId()).isEqualTo(OWNER_ACCOUNT_ID);
        assertThat(captor.getValue().getMaterialId()).isEqualTo(MATERIAL_ID);
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_not_duplicate_owner_access_row_when_it_exists() {
        when(materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, OWNER_ACCOUNT_ID)).thenReturn(true);

        materialAccessService.giveOwnerAccessIfGrained(MATERIAL_ID, OWNER_ACCOUNT_ID, MaterialAccessType.GRAINED);

        verify(materialAccessRepository, never()).save(any(MaterialAccess.class));
    }

    @Test
    void should_store_no_owner_access_row_when_access_type_is_not_grained() {
        materialAccessService.giveOwnerAccessIfGrained(MATERIAL_ID, OWNER_ACCOUNT_ID, MaterialAccessType.WORKSPACE_MEMBERS);

        verifyNoInteractions(materialAccessRepository, materialLockService);
    }

    @Test
    void should_revoke_access_of_an_account_under_lock_and_initialize_access_revoked_activity() {
        MaterialDto materialDto = buildMaterialDto();
        when(materialAccessRepository.updateByAccountIdAndMaterialId(MEMBER_ACCOUNT_ID, MATERIAL_ID, PASSIVE_ID)).thenReturn(1);

        materialAccessService.revokeAccess(materialDto, MEMBER_ACCOUNT_ID, PASSIVE_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        InOrder inOrder = inOrder(materialLockService, materialAccessRepository, materialActivityService);
        inOrder.verify(materialLockService).lockMaterialForAccessUpdate(MATERIAL_ID);
        inOrder.verify(materialAccessRepository).updateByAccountIdAndMaterialId(MEMBER_ACCOUNT_ID, MATERIAL_ID, PASSIVE_ID);
        inOrder.verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
        inOrder.verify(materialActivityService).initializeMaterialAccessRevokedActivity(OWNER_ACCOUNT_ID, SESSION_ID, materialDto, MEMBER_ACCOUNT_ID);
    }

    @Test
    void should_not_initialize_access_revoked_activity_when_account_had_no_access() {
        MaterialDto materialDto = buildMaterialDto();
        when(materialAccessRepository.updateByAccountIdAndMaterialId(MEMBER_ACCOUNT_ID, MATERIAL_ID, PASSIVE_ID)).thenReturn(0);

        materialAccessService.revokeAccess(materialDto, MEMBER_ACCOUNT_ID, PASSIVE_ID, OWNER_ACCOUNT_ID, SESSION_ID);

        verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_unlock_material_when_revoke_fails() {
        doThrow(new IllegalStateException("update failed")).when(materialAccessRepository).updateByAccountIdAndMaterialId(MEMBER_ACCOUNT_ID, MATERIAL_ID, PASSIVE_ID);

        MaterialDto materialDto = buildMaterialDto();

        assertThatThrownBy(() -> materialAccessService.revokeAccess(materialDto, MEMBER_ACCOUNT_ID, PASSIVE_ID, OWNER_ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
        verifyNoInteractions(materialActivityService);
    }

    @Test
    void should_revoke_every_access_of_a_material_under_lock() {
        materialAccessService.revokeEveryAccess(MATERIAL_ID, PASSIVE_ID);

        InOrder inOrder = inOrder(materialLockService, materialAccessRepository);
        inOrder.verify(materialLockService).lockMaterialForAccessUpdate(MATERIAL_ID);
        inOrder.verify(materialAccessRepository).updateByMaterialId(MATERIAL_ID, PASSIVE_ID);
        inOrder.verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
    }

    @Test
    void should_unlock_material_when_revoke_every_access_fails() {
        doThrow(new IllegalStateException("update failed")).when(materialAccessRepository).updateByMaterialId(MATERIAL_ID, PASSIVE_ID);

        assertThatThrownBy(() -> materialAccessService.revokeEveryAccess(MATERIAL_ID, PASSIVE_ID))
                .isInstanceOf(IllegalStateException.class);

        verify(materialLockService).unlockMaterialForAccessUpdate(MATERIAL_ID);
    }

    @Test
    void should_report_access_from_repository() {
        when(materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, MEMBER_ACCOUNT_ID)).thenReturn(true);
        when(materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(MATERIAL_ID, OWNER_ACCOUNT_ID)).thenReturn(false);

        boolean memberHasAccess = materialAccessService.hasAccess(MATERIAL_ID, MEMBER_ACCOUNT_ID);
        boolean ownerHasAccess = materialAccessService.hasAccess(MATERIAL_ID, OWNER_ACCOUNT_ID);

        assertThat(memberHasAccess).isTrue();
        assertThat(ownerHasAccess).isFalse();
    }

    private MaterialDto buildMaterialDto() {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(MATERIAL_ID);
        return materialDto;
    }
}
