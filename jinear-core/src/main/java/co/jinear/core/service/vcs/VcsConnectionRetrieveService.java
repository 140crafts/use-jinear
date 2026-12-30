package co.jinear.core.service.vcs;

import co.jinear.core.converter.vcs.VcsConnectionDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.entity.vcs.VcsConnection;
import co.jinear.core.repository.vcs.VcsConnectionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VcsConnectionRetrieveService {

    private final VcsConnectionRepository vcsConnectionRepository;
    private final VcsConnectionDtoConverter vcsConnectionDtoConverter;

    public VcsConnection retrieveEntity(String workspaceId, String vcsConnectionId) {
        log.info("Retrieve vcs connection entity has started. workspaceId: {}, vcsConnectionId: {}", workspaceId, vcsConnectionId);
        return vcsConnectionRepository.findByVcsConnectionIdAndWorkspaceIdAndPassiveIdIsNull(vcsConnectionId, workspaceId)
                .orElseThrow(NotFoundException::new);
    }

    public List<VcsConnectionDto> retrieveConnectionsOfWorkspace(String workspaceId) {
        log.info("Retrieve vcs connections of workspace has started. workspaceId: {}", workspaceId);
        return vcsConnectionRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(workspaceId).stream()
                .map(vcsConnectionDtoConverter::convert)
                .toList();
    }
}
