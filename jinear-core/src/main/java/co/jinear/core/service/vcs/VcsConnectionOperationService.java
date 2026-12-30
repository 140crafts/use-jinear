package co.jinear.core.service.vcs;

import co.jinear.core.converter.vcs.VcsConnectionDtoConverter;
import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.entity.vcs.VcsConnection;
import co.jinear.core.model.vo.vcs.VcsConnectionInitializeVo;
import co.jinear.core.repository.vcs.VcsConnectionRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.vcs.VcsAccessTokenEncryptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VcsConnectionOperationService {

    private final VcsConnectionRepository vcsConnectionRepository;
    private final VcsConnectionRetrieveService vcsConnectionRetrieveService;
    private final VcsConnectionDtoConverter vcsConnectionDtoConverter;
    private final VcsAccessTokenEncryptor vcsAccessTokenEncryptor;
    private final PassiveService passiveService;

    public VcsConnectionDto initialize(VcsConnectionInitializeVo vcsConnectionInitializeVo) {
        log.info("Initialize vcs connection has started. vcsConnectionInitializeVo: {}", vcsConnectionInitializeVo);
        VcsConnection vcsConnection = new VcsConnection();
        vcsConnection.setWorkspaceId(vcsConnectionInitializeVo.getWorkspaceId());
        vcsConnection.setProvider(vcsConnectionInitializeVo.getProvider());
        vcsConnection.setBaseUrl(vcsConnectionInitializeVo.getBaseUrl());
        vcsConnection.setEncryptedAccessToken(vcsAccessTokenEncryptor.encrypt(vcsConnectionInitializeVo.getAccessToken()));
        vcsConnection.setTokenWriteAccess(vcsConnectionInitializeVo.getTokenWriteAccess());
        VcsConnection saved = vcsConnectionRepository.save(vcsConnection);
        return vcsConnectionDtoConverter.convert(saved);
    }

    @Transactional
    public void removeConnectionAndDeleteAccessToken(String workspaceId, String vcsConnectionId, String performingAccountId) {
        log.info("Remove vcs connection has started. workspaceId: {}, vcsConnectionId: {}, performingAccountId: {}", workspaceId, vcsConnectionId, performingAccountId);
        VcsConnection vcsConnection = vcsConnectionRetrieveService.retrieveEntity(workspaceId, vcsConnectionId);
        vcsConnection.setPassiveId(passiveService.createUserActionPassive(performingAccountId));
        vcsConnection.setEncryptedAccessToken(null);
        vcsConnectionRepository.save(vcsConnection);
    }
}
