package co.jinear.core.model.vo.vcs;

import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class VcsConnectionInitializeVo {

    private String workspaceId;
    private VcsProvider provider;
    private String baseUrl;
    @ToString.Exclude
    private String accessToken;
    private VcsTokenWriteAccess tokenWriteAccess;
}
