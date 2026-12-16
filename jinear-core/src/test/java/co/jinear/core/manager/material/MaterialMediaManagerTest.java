package co.jinear.core.manager.material;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.material.MaterialDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.material.MaterialType;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.material.MaterialAccessValidationService;
import co.jinear.core.service.material.MaterialRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

import java.net.URI;
import java.net.URL;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MaterialMediaManagerTest extends BaseTest {

    private static final String FILE_ID = "file-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String MEMBER_ACCOUNT_ID = "member";
    private static final String STRANGER_ACCOUNT_ID = "stranger";
    private static final String DOWNLOAD_URL = "https://storage.example/file-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private MaterialRetrieveService materialRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private MaterialAccessValidationService materialAccessValidationService;

    private MaterialMediaManager materialMediaManager;

    @BeforeEach
    void setUp() {
        materialMediaManager = new MaterialMediaManager(
                sessionInfoService,
                materialRetrieveService,
                workspaceValidator,
                mediaRetrieveService,
                materialAccessValidationService
        );
    }

    @Test
    void should_redirect_member_to_download_link_with_file_name_after_access_checks() throws Exception {
        AccessibleMediaDto media = new AccessibleMediaDto();
        MaterialDto materialDto = buildFile(MaterialAccessType.WORKSPACE_MEMBERS);
        materialDto.setMedia(media);
        URL downloadUrl = URI.create(DOWNLOAD_URL).toURL();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(MEMBER_ACCOUNT_ID);
        when(materialRetrieveService.retrieve(FILE_ID, MaterialType.FILE)).thenReturn(materialDto);
        when(mediaRetrieveService.retrievePresignedPublicDownloadLink(media)).thenReturn(downloadUrl);

        materialMediaManager.downloadMaterialMedia(response, FILE_ID);

        assertThat(response.getRedirectedUrl()).isEqualTo(DOWNLOAD_URL);
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("attachment; filename=\"report.pdf\"");
        InOrder inOrder = inOrder(sessionInfoService, materialRetrieveService, workspaceValidator, materialAccessValidationService, mediaRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountIdInclAnonymous();
        inOrder.verify(materialRetrieveService).retrieve(FILE_ID, MaterialType.FILE);
        inOrder.verify(workspaceValidator).validateHasAccess(MEMBER_ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(materialAccessValidationService).validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto);
        inOrder.verify(mediaRetrieveService).retrievePresignedPublicDownloadLink(media);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_not_let_an_account_outside_the_workspace_download_a_members_only_file() {
        MaterialDto materialDto = buildFile(MaterialAccessType.WORKSPACE_MEMBERS);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(STRANGER_ACCOUNT_ID);
        when(materialRetrieveService.retrieve(FILE_ID, MaterialType.FILE)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(STRANGER_ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> materialMediaManager.downloadMaterialMedia(response, FILE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_not_let_a_member_without_read_access_download_the_file() {
        MaterialDto materialDto = buildFile(MaterialAccessType.GRAINED);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(MEMBER_ACCOUNT_ID);
        when(materialRetrieveService.retrieve(FILE_ID, MaterialType.FILE)).thenReturn(materialDto);
        doThrow(new NoAccessException()).when(materialAccessValidationService).validateMaterialReadAccess(MEMBER_ACCOUNT_ID, materialDto);

        assertThatThrownBy(() -> materialMediaManager.downloadMaterialMedia(response, FILE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_not_download_an_id_that_is_not_a_file() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(materialRetrieveService.retrieve("notebook-1", MaterialType.FILE)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> materialMediaManager.downloadMaterialMedia(response, "notebook-1"))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_skip_the_membership_check_for_a_file_shared_with_anyone_with_the_link() throws Exception {
        MaterialDto materialDto = buildFile(MaterialAccessType.ANYONE_WITH_LINK);
        URL downloadUrl = URI.create(DOWNLOAD_URL).toURL();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(materialRetrieveService.retrieve(FILE_ID, MaterialType.FILE)).thenReturn(materialDto);
        when(mediaRetrieveService.retrievePresignedPublicDownloadLink(null)).thenReturn(downloadUrl);

        materialMediaManager.downloadMaterialMedia(response, FILE_ID);

        assertThat(response.getRedirectedUrl()).isEqualTo(DOWNLOAD_URL);
        verifyNoInteractions(workspaceValidator, materialAccessValidationService);
    }

    private MaterialDto buildFile(MaterialAccessType accessType) {
        MaterialDto materialDto = new MaterialDto();
        materialDto.setMaterialId(FILE_ID);
        materialDto.setWorkspaceId(WORKSPACE_ID);
        materialDto.setMaterialType(MaterialType.FILE);
        materialDto.setMaterialAccessType(accessType);
        materialDto.setName("report.pdf");
        return materialDto;
    }
}
