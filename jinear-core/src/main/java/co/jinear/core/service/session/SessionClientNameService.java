package co.jinear.core.service.session;

import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.repository.SessionInfoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SessionClientNameService {

    private final SessionInfoRepository sessionInfoRepository;

    public Map<String, String> retrieveClientNamesOfConnectionSessions(Collection<String> sessionInfoIds) {
        List<String> distinctSessionInfoIds = sessionInfoIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (distinctSessionInfoIds.isEmpty()) {
            return Map.of();
        }
        return sessionInfoRepository.findAllBySessionInfoIdInAndProviderAndClientNameIsNotNull(distinctSessionInfoIds, ProviderType.OAUTH_CONNECTION).stream()
                .collect(Collectors.toMap(SessionInfo::getSessionInfoId, SessionInfo::getClientName));
    }
}
