package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.workspace.Workspace;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/workspace_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/workspace_repository_revert.sql")
class WorkspaceRepositoryTest extends BaseJpaTest {

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Test
    void should_list_active_workspaces_among_given_ids() {
        List<Workspace> workspaces = workspaceRepository.findAllByWorkspaceIdIsInAndPassiveIdIsNull(List.of("jpa-ws-one", "jpa-ws-two", "jpa-ws-deleted", "jpa-ws-unknown"));

        assertThat(workspaces).extracting(Workspace::getWorkspaceId).containsExactlyInAnyOrder("jpa-ws-one", "jpa-ws-two");
    }

    @Test
    void should_page_active_workspaces_newest_first() {
        Page<Workspace> page = workspaceRepository.findAllByPassiveIdIsNullOrderByCreatedDateDesc(PageRequest.of(0, 2));

        assertThat(page.getContent()).extracting(Workspace::getWorkspaceId).containsExactly("jpa-ws-two", "jpa-ws-one");
    }

    @Test
    void should_find_active_workspace_by_current_username() {
        Optional<Workspace> byHandle = workspaceRepository.findByUsername_UsernameAndUsername_PassiveIdIsNullAndPassiveIdIsNull("jpa-ws-handle-one");
        Optional<Workspace> byOldHandle = workspaceRepository.findByUsername_UsernameAndUsername_PassiveIdIsNullAndPassiveIdIsNull("jpa-ws-old-handle");
        Optional<Workspace> ofDeletedWorkspace = workspaceRepository.findByUsername_UsernameAndUsername_PassiveIdIsNullAndPassiveIdIsNull("jpa-ws-handle-deleted");

        assertThat(byHandle).map(Workspace::getWorkspaceId).contains("jpa-ws-one");
        assertThat(byOldHandle).isEmpty();
        assertThat(ofDeletedWorkspace).isEmpty();
    }

    @Test
    void should_find_active_workspace_by_id() {
        Optional<Workspace> active = workspaceRepository.findByWorkspaceIdAndPassiveIdIsNull("jpa-ws-two");
        Optional<Workspace> deleted = workspaceRepository.findByWorkspaceIdAndPassiveIdIsNull("jpa-ws-deleted");

        assertThat(active).isPresent();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_count_workspaces_that_are_not_removed() {
        Long count = workspaceRepository.countAllByPassiveIdIsNull();

        long expected = workspaceRepository.findAll().stream().filter(workspace -> workspace.getPassiveId() == null).count();
        assertThat(count).isEqualTo(expected);
        assertThat(count).isGreaterThanOrEqualTo(2L);
    }
}
