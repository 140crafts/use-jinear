package co.jinear.core.model.dto.vcs;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class VcsConnectionDto extends BaseDto {

    private String vcsConnectionId;
    private String workspaceId;
    private VcsProvider provider;
    private String baseUrl;
    private VcsTokenWriteAccess tokenWriteAccess;
}
