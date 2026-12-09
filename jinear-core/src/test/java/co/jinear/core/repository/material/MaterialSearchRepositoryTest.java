package co.jinear.core.repository.material;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.enumtype.material.MaterialSearchContentFilterType;
import co.jinear.core.model.enumtype.material.MaterialSearchSortType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.model.vo.material.MaterialSearchVo;
import co.jinear.core.repository.criteriabuilder.MaterialSearchCriteriaBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import({MaterialSearchRepository.class, MaterialSearchCriteriaBuilder.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/material_search_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/material_search_repository_revert.sql")
class MaterialSearchRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-ms-workspace";
    private static final String OWNER_ACCOUNT_ID = "jpa-ms-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "jpa-ms-account-member";
    private static final String GRAINED_ACCOUNT_ID = "jpa-ms-account-grained";
    private static final String REMOVED_MEMBER_ACCOUNT_ID = "jpa-ms-account-removed";
    private static final String OUTSIDER_ACCOUNT_ID = "jpa-ms-account-outsider";

    @Autowired
    private MaterialSearchRepository materialSearchRepository;

    @Test
    void should_return_active_root_materials_of_the_workspace_folders_first_and_newest_first() {
        MaterialSearchVo materialSearchVo = buildSearch();

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly(
                "jpa-ms-folder-other-owner",
                "jpa-ms-folder-root",
                "jpa-ms-file-text",
                "jpa-ms-file-video",
                "jpa-ms-file-image",
                "jpa-ms-file-pdf");
        assertThat(page.getTotalElements()).isEqualTo(6L);
    }

    @Test
    void should_leave_out_files_whose_upload_is_not_completed() {
        MaterialSearchVo materialSearchVo = buildSearch();

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).doesNotContain("jpa-ms-file-waiting");
    }

    @Test
    void should_return_children_of_the_given_parent_folder() {
        MaterialSearchVo rootChildrenSearch = buildSearch();
        rootChildrenSearch.setParentMaterialId("jpa-ms-folder-root");
        MaterialSearchVo subFolderChildrenSearch = buildSearch();
        subFolderChildrenSearch.setParentMaterialId("jpa-ms-folder-sub");

        Page<Material> rootChildrenPage = materialSearchRepository.search(rootChildrenSearch);
        Page<Material> subFolderChildrenPage = materialSearchRepository.search(subFolderChildrenSearch);

        assertThat(materialIds(rootChildrenPage)).containsExactly("jpa-ms-folder-sub");
        assertThat(materialIds(subFolderChildrenPage)).containsExactly("jpa-ms-file-word");
    }

    @Test
    void should_filter_by_material_type() {
        MaterialSearchVo folderSearch = buildSearch();
        folderSearch.setMaterialType(MaterialType.FOLDER);
        MaterialSearchVo fileSearch = buildSearch();
        fileSearch.setMaterialType(MaterialType.FILE);

        Page<Material> folderPage = materialSearchRepository.search(folderSearch);
        Page<Material> filePage = materialSearchRepository.search(fileSearch);

        assertThat(materialIds(folderPage)).containsExactly("jpa-ms-folder-other-owner", "jpa-ms-folder-root");
        assertThat(materialIds(filePage)).containsExactly("jpa-ms-file-text", "jpa-ms-file-video", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_return_materials_of_every_workspace_when_no_workspace_is_given() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setWorkspaceId(null);
        materialSearchVo.setMaterialType(MaterialType.FOLDER);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).contains("jpa-ms-folder-other-workspace", "jpa-ms-folder-root");
    }

    @Test
    void should_show_a_member_what_they_own_what_the_workspace_shares_and_what_has_a_link() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(MEMBER_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-folder-other-owner", "jpa-ms-folder-root", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_show_the_owner_every_material_the_owner_owns_and_every_link_material() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(OWNER_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-folder-root", "jpa-ms-file-text", "jpa-ms-file-video", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_show_grained_material_to_the_account_that_has_an_active_access() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(GRAINED_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-folder-root", "jpa-ms-file-text", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_not_show_grained_material_when_the_access_of_the_account_was_revoked() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(MEMBER_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).doesNotContain("jpa-ms-file-text");
    }

    @Test
    void should_show_only_link_materials_to_a_removed_workspace_member() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(REMOVED_MEMBER_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-folder-root", "jpa-ms-file-image");
    }

    @Test
    void should_show_only_link_materials_to_an_account_outside_the_workspace() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(OUTSIDER_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-folder-root", "jpa-ms-file-image");
    }

    @Test
    void should_not_return_the_same_material_twice_when_the_workspace_has_many_members() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setAccountIdPerspective(OWNER_ACCOUNT_ID);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        List<String> materialIds = materialIds(page);
        assertThat(materialIds).doesNotHaveDuplicates();
        assertThat(page.getTotalElements()).isEqualTo(materialIds.size());
    }

    @Test
    void should_return_images_and_videos_of_every_folder_when_filtering_by_image() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setMaterialSearchContentFilterType(MaterialSearchContentFilterType.IMAGE);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-file-video", "jpa-ms-file-image");
    }

    @Test
    void should_return_documents_of_every_folder_when_filtering_by_doc() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setMaterialSearchContentFilterType(MaterialSearchContentFilterType.DOC);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-file-word", "jpa-ms-file-text", "jpa-ms-file-pdf");
    }

    @Test
    void should_return_only_public_files_when_filtering_by_shared() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setMaterialSearchContentFilterType(MaterialSearchContentFilterType.SHARED);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(materialIds(page)).containsExactly("jpa-ms-file-image");
    }

    @Test
    void should_sort_by_name() {
        MaterialSearchVo ascendingSearch = buildFileSearch(MaterialSearchSortType.NAME_ASC);
        MaterialSearchVo descendingSearch = buildFileSearch(MaterialSearchSortType.NAME_DESC);

        Page<Material> ascendingPage = materialSearchRepository.search(ascendingSearch);
        Page<Material> descendingPage = materialSearchRepository.search(descendingSearch);

        assertThat(materialIds(ascendingPage)).containsExactly("jpa-ms-file-pdf", "jpa-ms-file-image", "jpa-ms-file-video", "jpa-ms-file-text");
        assertThat(materialIds(descendingPage)).containsExactly("jpa-ms-file-text", "jpa-ms-file-video", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_sort_by_media_size() {
        MaterialSearchVo ascendingSearch = buildFileSearch(MaterialSearchSortType.SIZE_ASC);
        MaterialSearchVo descendingSearch = buildFileSearch(MaterialSearchSortType.SIZE_DESC);

        Page<Material> ascendingPage = materialSearchRepository.search(ascendingSearch);
        Page<Material> descendingPage = materialSearchRepository.search(descendingSearch);

        assertThat(materialIds(ascendingPage)).containsExactly("jpa-ms-file-text", "jpa-ms-file-image", "jpa-ms-file-video", "jpa-ms-file-pdf");
        assertThat(materialIds(descendingPage)).containsExactly("jpa-ms-file-pdf", "jpa-ms-file-video", "jpa-ms-file-image", "jpa-ms-file-text");
    }

    @Test
    void should_sort_by_creation_date() {
        MaterialSearchVo ascendingSearch = buildFileSearch(MaterialSearchSortType.IDATE_ASC);
        MaterialSearchVo descendingSearch = buildFileSearch(MaterialSearchSortType.IDATE_DESC);

        Page<Material> ascendingPage = materialSearchRepository.search(ascendingSearch);
        Page<Material> descendingPage = materialSearchRepository.search(descendingSearch);

        assertThat(materialIds(ascendingPage)).containsExactly("jpa-ms-file-pdf", "jpa-ms-file-image", "jpa-ms-file-video", "jpa-ms-file-text");
        assertThat(materialIds(descendingPage)).containsExactly("jpa-ms-file-text", "jpa-ms-file-video", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_sort_by_last_update_date() {
        MaterialSearchVo ascendingSearch = buildFileSearch(MaterialSearchSortType.UDATE_ASC);
        MaterialSearchVo descendingSearch = buildFileSearch(MaterialSearchSortType.UDATE_DESC);

        Page<Material> ascendingPage = materialSearchRepository.search(ascendingSearch);
        Page<Material> descendingPage = materialSearchRepository.search(descendingSearch);

        assertThat(materialIds(ascendingPage)).containsExactly("jpa-ms-file-video", "jpa-ms-file-text", "jpa-ms-file-image", "jpa-ms-file-pdf");
        assertThat(materialIds(descendingPage)).containsExactly("jpa-ms-file-pdf", "jpa-ms-file-image", "jpa-ms-file-text", "jpa-ms-file-video");
    }

    @Test
    void should_order_only_by_material_type_when_no_sort_is_given() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setMaterialSearchSortType(null);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        List<String> materialIds = materialIds(page);
        assertThat(materialIds.subList(0, 2)).containsExactlyInAnyOrder("jpa-ms-folder-other-owner", "jpa-ms-folder-root");
        assertThat(materialIds.subList(2, 6)).containsExactlyInAnyOrder("jpa-ms-file-text", "jpa-ms-file-video", "jpa-ms-file-image", "jpa-ms-file-pdf");
    }

    @Test
    void should_return_an_empty_page_with_the_total_when_the_page_is_past_the_last_result() {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setPage(1);

        Page<Material> page = materialSearchRepository.search(materialSearchVo);

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isEqualTo(6L);
    }

    private MaterialSearchVo buildSearch() {
        MaterialSearchVo materialSearchVo = new MaterialSearchVo();
        materialSearchVo.setWorkspaceId(WORKSPACE_ID);
        return materialSearchVo;
    }

    private MaterialSearchVo buildFileSearch(MaterialSearchSortType sortType) {
        MaterialSearchVo materialSearchVo = buildSearch();
        materialSearchVo.setMaterialType(MaterialType.FILE);
        materialSearchVo.setMaterialSearchSortType(sortType);
        return materialSearchVo;
    }

    private List<String> materialIds(Page<Material> page) {
        return page.getContent()
                .stream()
                .map(Material::getMaterialId)
                .toList();
    }
}
