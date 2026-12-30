package co.jinear.core.service.vcs.client;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Optional;

@Component
public class VcsProviderClientFactory {

    private final EnumMap<VcsProvider, VcsProviderClient> clientMap = new EnumMap<>(VcsProvider.class);

    public VcsProviderClientFactory(List<VcsProviderClient> clients) {
        clients.forEach(client -> clientMap.put(client.getProvider(), client));
    }

    public VcsProviderClient getClient(VcsProvider provider) {
        return Optional.ofNullable(clientMap.get(provider)).orElseThrow(BusinessException::new);
    }
}
