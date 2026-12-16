package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.entity.workspace.WorkspaceSetting;
import co.jinear.core.model.enumtype.workspace.WorkspaceContentVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceDtoConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TITLE = "Jinear";
    private static final String DESCRIPTION = "Workspace description";
    private static final String USERNAME = "jinear";
    private static final String PASSIVE_ID = "passive-1";

    private final WorkspaceDtoConverter converter = Mappers.getMapper(WorkspaceDtoConverter.class);

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        Date lastUpdatedDate = new Date(2_000L);
        Username username = new Username();
        username.setUsername(USERNAME);
        WorkspaceSetting settings = new WorkspaceSetting();
        settings.setVisibility(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        settings.setContentVisibility(WorkspaceContentVisibilityType.HIDDEN);
        settings.setJoinType(WorkspaceJoinType.WITH_REQUEST);
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setTitle(TITLE);
        workspace.setDescription(DESCRIPTION);
        workspace.setTier(WorkspaceTier.PRO);
        workspace.setUsername(username);
        workspace.setSettings(settings);
        workspace.setCreatedDate(createdDate);
        workspace.setLastUpdatedDate(lastUpdatedDate);
        workspace.setPassiveId(PASSIVE_ID);

        WorkspaceDto result = converter.map(workspace);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTitle()).isEqualTo(TITLE);
        assertThat(result.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(result.getTier()).isEqualTo(WorkspaceTier.PRO);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getSettings().getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        assertThat(result.getSettings().getContentVisibility()).isEqualTo(WorkspaceContentVisibilityType.HIDDEN);
        assertThat(result.getSettings().getJoinType()).isEqualTo(WorkspaceJoinType.WITH_REQUEST);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getLastUpdatedDate()).isEqualTo(lastUpdatedDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_map_to_null_when_workspace_is_null() {
        WorkspaceDto result = converter.map(null);

        assertThat(result).isNull();
    }

    @Test
    void should_map_workspace_without_username_and_settings() {
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);

        WorkspaceDto result = converter.map(workspace);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getUsername()).isNull();
        assertThat(result.getSettings()).isNull();
    }
}
