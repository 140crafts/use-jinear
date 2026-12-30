package co.jinear.core.service.vcs;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.vcs.VcsConnectionDtoConverter;
import co.jinear.core.model.entity.vcs.VcsConnection;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import co.jinear.core.model.vo.vcs.VcsConnectionInitializeVo;
import co.jinear.core.repository.vcs.VcsConnectionRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.vcs.VcsAccessTokenEncryptor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VcsConnectionOperationServiceTest extends BaseTest {

    @Mock
    private VcsConnectionRepository vcsConnectionRepository;
    @Mock
    private VcsConnectionRetrieveService vcsConnectionRetrieveService;
    @Mock
    private VcsConnectionDtoConverter vcsConnectionDtoConverter;
    @Mock
    private VcsAccessTokenEncryptor vcsAccessTokenEncryptor;
    @Mock
    private PassiveService passiveService;
    @InjectMocks
    private VcsConnectionOperationService vcsConnectionOperationService;

    @Captor
    private ArgumentCaptor<VcsConnection> vcsConnectionCaptor;

    @Test
    void should_store_only_the_encrypted_token() {
        VcsConnectionInitializeVo vcsConnectionInitializeVo = new VcsConnectionInitializeVo();
        vcsConnectionInitializeVo.setWorkspaceId("workspace-1");
        vcsConnectionInitializeVo.setProvider(VcsProvider.GITLAB);
        vcsConnectionInitializeVo.setBaseUrl("https://gitlab.com");
        vcsConnectionInitializeVo.setAccessToken("glpat-token");
        vcsConnectionInitializeVo.setTokenWriteAccess(VcsTokenWriteAccess.READ_ONLY);
        when(vcsAccessTokenEncryptor.encrypt("glpat-token")).thenReturn("encrypted");

        vcsConnectionOperationService.initialize(vcsConnectionInitializeVo);

        verify(vcsConnectionRepository).save(vcsConnectionCaptor.capture());
        VcsConnection saved = vcsConnectionCaptor.getValue();
        assertThat(saved.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(saved.getProvider()).isEqualTo(VcsProvider.GITLAB);
        assertThat(saved.getBaseUrl()).isEqualTo("https://gitlab.com");
        assertThat(saved.getEncryptedAccessToken()).isEqualTo("encrypted");
        assertThat(saved.getTokenWriteAccess()).isEqualTo(VcsTokenWriteAccess.READ_ONLY);
    }

    @Test
    void should_delete_the_token_when_the_connection_is_removed() {
        VcsConnection vcsConnection = new VcsConnection();
        vcsConnection.setEncryptedAccessToken("encrypted");
        when(vcsConnectionRetrieveService.retrieveEntity("workspace-1", "connection-1")).thenReturn(vcsConnection);
        when(passiveService.createUserActionPassive("account-1")).thenReturn("passive-1");

        vcsConnectionOperationService.removeConnectionAndDeleteAccessToken("workspace-1", "connection-1", "account-1");

        verify(vcsConnectionRepository).save(vcsConnection);
        assertThat(vcsConnection.getPassiveId()).isEqualTo("passive-1");
        assertThat(vcsConnection.getEncryptedAccessToken()).isNull();
    }
}
