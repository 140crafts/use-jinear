package co.jinear.core.service.vcs.client;

import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;

public interface VcsProviderClient {

    VcsProvider getProvider();

    VcsTokenWriteAccess validateTokenAndRetrieveWriteAccess(String baseUrl, String accessToken);
}
