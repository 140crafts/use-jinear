package co.jinear.core.service.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.service.media.MediaOperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkspaceMediaServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private MediaOperationService mediaOperationService;

    private WorkspaceMediaService workspaceMediaService;

    @BeforeEach
    void setUp() {
        workspaceMediaService = new WorkspaceMediaService(mediaOperationService);
    }

    @Test
    void should_store_logo_as_public_profile_picture_owned_by_workspace() {
        MockMultipartFile logo = new MockMultipartFile("logo", "logo.png", "image/png", new byte[]{1, 2});
        AccessibleMediaDto accessibleMediaDto = new AccessibleMediaDto();
        when(mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(any(InitializeMediaVo.class))).thenReturn(accessibleMediaDto);

        AccessibleMediaDto result = workspaceMediaService.changeProfilePicture(logo, WORKSPACE_ID);

        assertThat(result).isSameAs(accessibleMediaDto);
        ArgumentCaptor<InitializeMediaVo> voCaptor = ArgumentCaptor.forClass(InitializeMediaVo.class);
        verify(mediaOperationService).initializeMediaAndDeletePreviousOfSameFileType(voCaptor.capture());
        InitializeMediaVo initializeMediaVo = voCaptor.getValue();
        assertThat(initializeMediaVo.getOwnerId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeMediaVo.getRelatedObjectId()).isEqualTo(WORKSPACE_ID);
        assertThat(initializeMediaVo.getFile()).isSameAs(logo);
        assertThat(initializeMediaVo.getFileType()).isEqualTo(FileType.PROFILE_PIC);
        assertThat(initializeMediaVo.getMediaOwnerType()).isEqualTo(MediaOwnerType.WORKSPACE);
        assertThat(initializeMediaVo.getVisibility()).isEqualTo(MediaVisibilityType.PUBLIC);
    }
}
