package co.jinear.core.repository.material;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.enumtype.material.MaterialType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/material_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/material_repository_revert.sql")
class MaterialRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-mt-workspace";
    private static final String OTHER_WORKSPACE_ID = "jpa-mt-workspace-two";
    private static final String OWNER_ID = "jpa-mt-owner";
    private static final String OTHER_OWNER_ID = "jpa-mt-other-owner";

    @Autowired
    private MaterialRepository materialRepository;

    @Test
    void should_find_active_material_by_id() {
        Optional<Material> result = materialRepository.findByMaterialIdAndPassiveIdIsNull("jpa-mt-file");

        assertThat(result).get().extracting(Material::getName).isEqualTo("file.pdf");
    }

    @Test
    void should_not_find_deleted_material_by_id() {
        Optional<Material> result = materialRepository.findByMaterialIdAndPassiveIdIsNull("jpa-mt-deleted-folder");

        assertThat(result).isEmpty();
    }

    @Test
    void should_find_active_materials_among_the_given_ids() {
        List<Material> result = materialRepository.findAllByMaterialIdInAndPassiveIdIsNull(List.of("jpa-mt-file", "jpa-mt-deleted-folder", "jpa-mt-unknown", "jpa-mt-root-folder"));

        assertThat(result).extracting(Material::getMaterialId).containsExactlyInAnyOrder("jpa-mt-file", "jpa-mt-root-folder");
    }

    @Test
    void should_check_that_active_material_belongs_to_workspace() {
        boolean inWorkspace = materialRepository.existsByMaterialIdAndWorkspaceIdAndPassiveIdIsNull("jpa-mt-file", WORKSPACE_ID);
        boolean inOtherWorkspace = materialRepository.existsByMaterialIdAndWorkspaceIdAndPassiveIdIsNull("jpa-mt-file", OTHER_WORKSPACE_ID);
        boolean deleted = materialRepository.existsByMaterialIdAndWorkspaceIdAndPassiveIdIsNull("jpa-mt-deleted-folder", WORKSPACE_ID);

        assertThat(inWorkspace).isTrue();
        assertThat(inOtherWorkspace).isFalse();
        assertThat(deleted).isFalse();
    }

    @Test
    void should_find_active_material_by_id_and_type() {
        Optional<Material> folder = materialRepository.findByMaterialIdAndMaterialTypeAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FOLDER);
        Optional<Material> wrongType = materialRepository.findByMaterialIdAndMaterialTypeAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FILE);
        Optional<Material> deleted = materialRepository.findByMaterialIdAndMaterialTypeAndPassiveIdIsNull("jpa-mt-deleted-folder", MaterialType.FOLDER);

        assertThat(folder).isPresent();
        assertThat(wrongType).isEmpty();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_check_that_active_material_has_the_type() {
        boolean folder = materialRepository.existsByMaterialIdAndMaterialTypeAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FOLDER);
        boolean file = materialRepository.existsByMaterialIdAndMaterialTypeAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FILE);
        boolean deleted = materialRepository.existsByMaterialIdAndMaterialTypeAndPassiveIdIsNull("jpa-mt-deleted-folder", MaterialType.FOLDER);

        assertThat(folder).isTrue();
        assertThat(file).isFalse();
        assertThat(deleted).isFalse();
    }

    @Test
    void should_check_that_active_material_has_the_type_in_workspace() {
        boolean inWorkspace = materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FOLDER, WORKSPACE_ID);
        boolean inOtherWorkspace = materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FOLDER, OTHER_WORKSPACE_ID);
        boolean wrongType = materialRepository.existsByMaterialIdAndMaterialTypeAndWorkspaceIdAndPassiveIdIsNull("jpa-mt-sub-folder", MaterialType.FILE, WORKSPACE_ID);

        assertThat(inWorkspace).isTrue();
        assertThat(inOtherWorkspace).isFalse();
        assertThat(wrongType).isFalse();
    }

    @Test
    void should_check_that_active_material_is_owned_by_account_in_workspace() {
        boolean owner = materialRepository.existsByWorkspaceIdAndMaterialIdAndOwnerIdAndPassiveIdIsNull(WORKSPACE_ID, "jpa-mt-file", OWNER_ID);
        boolean otherOwner = materialRepository.existsByWorkspaceIdAndMaterialIdAndOwnerIdAndPassiveIdIsNull(WORKSPACE_ID, "jpa-mt-file", OTHER_OWNER_ID);
        boolean otherWorkspace = materialRepository.existsByWorkspaceIdAndMaterialIdAndOwnerIdAndPassiveIdIsNull(OTHER_WORKSPACE_ID, "jpa-mt-file", OWNER_ID);
        boolean deleted = materialRepository.existsByWorkspaceIdAndMaterialIdAndOwnerIdAndPassiveIdIsNull(WORKSPACE_ID, "jpa-mt-deleted-folder", OWNER_ID);

        assertThat(owner).isTrue();
        assertThat(otherOwner).isFalse();
        assertThat(otherWorkspace).isFalse();
        assertThat(deleted).isFalse();
    }

    @Test
    void should_find_deleted_files_whose_media_is_not_deleted_yet() {
        Page<Material> result = materialRepository.findAllByMaterialTypeAndPassiveIdIsNotNullAndMedia_PassiveIdIsNull(MaterialType.FILE, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Material::getMaterialId).containsExactlyInAnyOrder("jpa-mt-deleted-file-active-media", "jpa-mt-deleted-file-second");
    }

    @Test
    void should_page_deleted_files_whose_media_is_not_deleted_yet() {
        Page<Material> result = materialRepository.findAllByMaterialTypeAndPassiveIdIsNotNullAndMedia_PassiveIdIsNull(MaterialType.FILE, PageRequest.of(0, 1));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    void should_filter_deleted_materials_by_the_given_type() {
        Page<Material> result = materialRepository.findAllByMaterialTypeAndPassiveIdIsNotNullAndMedia_PassiveIdIsNull(MaterialType.FOLDER, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Material::getMaterialId).containsExactly("jpa-mt-deleted-folder");
    }
}
