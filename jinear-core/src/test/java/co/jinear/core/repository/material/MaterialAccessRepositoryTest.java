package co.jinear.core.repository.material;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.material.MaterialAccess;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/material_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/material_repository_revert.sql")
class MaterialAccessRepositoryTest extends BaseJpaTest {

    private static final String SUB_FOLDER_ID = "jpa-mt-sub-folder";
    private static final String ROOT_FOLDER_ID = "jpa-mt-root-folder";
    private static final String NEW_PASSIVE_ID = "jpa-mt-new-passive";

    @Autowired
    private MaterialAccessRepository materialAccessRepository;

    @Test
    void should_find_active_accesses_of_material_oldest_first() {
        Page<MaterialAccess> result = materialAccessRepository.findAllByMaterialIdAndPassiveIdIsNullOrderByCreatedDateAsc(SUB_FOLDER_ID, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(MaterialAccess::getMaterialAccessId).containsExactly("jpa-mt-access-first", "jpa-mt-access-second", "jpa-mt-access-third");
        assertThat(result.getTotalElements()).isEqualTo(3);
    }

    @Test
    void should_page_active_accesses_of_material() {
        Page<MaterialAccess> result = materialAccessRepository.findAllByMaterialIdAndPassiveIdIsNullOrderByCreatedDateAsc(SUB_FOLDER_ID, PageRequest.of(1, 2));

        assertThat(result.getContent()).extracting(MaterialAccess::getMaterialAccessId).containsExactly("jpa-mt-access-third");
        assertThat(result.getTotalElements()).isEqualTo(3);
    }

    @Test
    void should_check_that_account_has_active_access_to_material() {
        boolean granted = materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(SUB_FOLDER_ID, "jpa-mt-account-first");
        boolean revoked = materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(SUB_FOLDER_ID, "jpa-mt-account-revoked");
        boolean otherMaterial = materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(ROOT_FOLDER_ID, "jpa-mt-account-second");
        boolean unknownAccount = materialAccessRepository.existsByMaterialIdAndAccountIdAndPassiveIdIsNull(SUB_FOLDER_ID, "jpa-mt-account-unknown");

        assertThat(granted).isTrue();
        assertThat(revoked).isFalse();
        assertThat(otherMaterial).isFalse();
        assertThat(unknownAccount).isFalse();
    }

    @Test
    void should_revoke_only_the_access_of_the_given_account_on_the_given_material() {
        materialAccessRepository.updateByAccountIdAndMaterialId("jpa-mt-account-first", SUB_FOLDER_ID, NEW_PASSIVE_ID);

        MaterialAccess revoked = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-first");
        MaterialAccess sameMaterialOtherAccount = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-second");
        MaterialAccess sameAccountOtherMaterial = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-other-material");
        assertThat(revoked.getPassiveId()).isEqualTo(NEW_PASSIVE_ID);
        assertThat(revoked.getLastUpdatedDate()).isNotNull();
        assertThat(sameMaterialOtherAccount.getPassiveId()).isNull();
        assertThat(sameAccountOtherMaterial.getPassiveId()).isNull();
    }

    @Test
    void should_keep_the_passive_id_of_an_access_that_was_already_revoked() {
        materialAccessRepository.updateByAccountIdAndMaterialId("jpa-mt-account-revoked", SUB_FOLDER_ID, NEW_PASSIVE_ID);

        MaterialAccess alreadyRevoked = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-revoked");
        assertThat(alreadyRevoked.getPassiveId()).isEqualTo("jpa-mt-old-passive");
    }

    @Test
    void should_revoke_every_active_access_of_the_material() {
        materialAccessRepository.updateByMaterialId(SUB_FOLDER_ID, NEW_PASSIVE_ID);

        MaterialAccess first = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-first");
        MaterialAccess second = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-second");
        MaterialAccess third = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-third");
        MaterialAccess alreadyRevoked = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-revoked");
        MaterialAccess otherMaterial = testEntityManager.find(MaterialAccess.class, "jpa-mt-access-other-material");
        assertThat(first.getPassiveId()).isEqualTo(NEW_PASSIVE_ID);
        assertThat(second.getPassiveId()).isEqualTo(NEW_PASSIVE_ID);
        assertThat(third.getPassiveId()).isEqualTo(NEW_PASSIVE_ID);
        assertThat(first.getLastUpdatedDate()).isNotNull();
        assertThat(alreadyRevoked.getPassiveId()).isEqualTo("jpa-mt-old-passive");
        assertThat(otherMaterial.getPassiveId()).isNull();
    }
}
