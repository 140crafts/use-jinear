package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceSettingConverter;
import co.jinear.core.model.dto.workspace.WorkspaceSettingDto;
import co.jinear.core.model.entity.workspace.WorkspaceSetting;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import co.jinear.core.model.vo.workspace.WorkspaceSettingsInitializeVo;
import co.jinear.core.repository.WorkspaceSettingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkspaceSettingServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private WorkspaceSettingRepository workspaceSettingRepository;
    @Mock
    private WorkspaceSettingConverter workspaceSettingConverter;

    private WorkspaceSettingService workspaceSettingService;

    @BeforeEach
    void setUp() {
        workspaceSettingService = new WorkspaceSettingService(workspaceSettingRepository, workspaceSettingConverter);
    }

    @Test
    void should_save_settings_with_visibility_and_join_type() {
        WorkspaceSettingsInitializeVo workspaceSettingsInitializeVo = new WorkspaceSettingsInitializeVo();
        workspaceSettingsInitializeVo.setWorkspaceId(WORKSPACE_ID);
        workspaceSettingsInitializeVo.setVisibility(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        workspaceSettingsInitializeVo.setJoinType(WorkspaceJoinType.NEVER);
        WorkspaceSetting savedWorkspaceSetting = new WorkspaceSetting();
        WorkspaceSettingDto workspaceSettingDto = new WorkspaceSettingDto();
        when(workspaceSettingRepository.save(any(WorkspaceSetting.class))).thenReturn(savedWorkspaceSetting);
        when(workspaceSettingConverter.map(savedWorkspaceSetting)).thenReturn(workspaceSettingDto);

        WorkspaceSettingDto result = workspaceSettingService.initializeWorkspaceSettings(workspaceSettingsInitializeVo);

        assertThat(result).isSameAs(workspaceSettingDto);
        ArgumentCaptor<WorkspaceSetting> settingCaptor = ArgumentCaptor.forClass(WorkspaceSetting.class);
        verify(workspaceSettingRepository).save(settingCaptor.capture());
        WorkspaceSetting workspaceSetting = settingCaptor.getValue();
        assertThat(workspaceSetting.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceSetting.getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_UNLISTED);
        assertThat(workspaceSetting.getJoinType()).isEqualTo(WorkspaceJoinType.NEVER);
    }
}
