package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.entity.workspace.WorkspaceSetting;
import co.jinear.core.model.enumtype.workspace.WorkspaceContentVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceSettingConverterTest extends BaseTest {

    private static final String PASSIVE_ID = "passive-1";

    private final WorkspaceSettingConverter converter = Mappers.getMapper(WorkspaceSettingConverter.class);

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        Date lastUpdatedDate = new Date(2_000L);
        WorkspaceSetting workspaceSetting = new WorkspaceSetting();
        workspaceSetting.setVisibility(WorkspaceVisibilityType.HIDDEN_LISTED);
        workspaceSetting.setContentVisibility(WorkspaceContentVisibilityType.HIDDEN);
        workspaceSetting.setJoinType(WorkspaceJoinType.WITH_PASSWORD);
        workspaceSetting.setCreatedDate(createdDate);
        workspaceSetting.setLastUpdatedDate(lastUpdatedDate);
        workspaceSetting.setPassiveId(PASSIVE_ID);

        WorkspaceSettingDto result = converter.map(workspaceSetting);

        assertThat(result.getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_LISTED);
        assertThat(result.getContentVisibility()).isEqualTo(WorkspaceContentVisibilityType.HIDDEN);
        assertThat(result.getJoinType()).isEqualTo(WorkspaceJoinType.WITH_PASSWORD);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getLastUpdatedDate()).isEqualTo(lastUpdatedDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_map_to_null_when_setting_is_null() {
        WorkspaceSettingDto result = converter.map(null);

        assertThat(result).isNull();
    }
}
