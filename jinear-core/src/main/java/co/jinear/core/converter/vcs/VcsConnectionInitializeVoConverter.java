package co.jinear.core.converter.vcs;

import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.request.vcs.VcsConnectionInitializeRequest;
import co.jinear.core.model.vo.vcs.VcsConnectionInitializeVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class VcsConnectionInitializeVoConverter {

    private static final String SLASH = "/";

    public VcsConnectionInitializeVo convert(String workspaceId, VcsConnectionInitializeRequest vcsConnectionInitializeRequest) {
        VcsProvider provider = vcsConnectionInitializeRequest.getProvider();
        VcsConnectionInitializeVo vcsConnectionInitializeVo = new VcsConnectionInitializeVo();
        vcsConnectionInitializeVo.setWorkspaceId(workspaceId);
        vcsConnectionInitializeVo.setProvider(provider);
        vcsConnectionInitializeVo.setBaseUrl(retrieveBaseUrlOrHostedBaseUrl(provider, vcsConnectionInitializeRequest.getBaseUrl()));
        vcsConnectionInitializeVo.setAccessToken(vcsConnectionInitializeRequest.getAccessToken().strip());
        return vcsConnectionInitializeVo;
    }

    private String retrieveBaseUrlOrHostedBaseUrl(VcsProvider provider, String baseUrl) {
        return Optional.ofNullable(baseUrl)
                .map(String::strip)
                .map(strippedBaseUrl -> StringUtils.stripEnd(strippedBaseUrl, SLASH))
                .filter(StringUtils::isNotBlank)
                .orElseGet(provider::getHostedBaseUrl);
    }
}
