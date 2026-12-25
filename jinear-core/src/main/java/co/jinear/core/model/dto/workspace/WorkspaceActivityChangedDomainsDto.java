package co.jinear.core.model.dto.workspace;

import co.jinear.core.model.enumtype.workspace.WorkspaceActivityDomain;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class WorkspaceActivityChangedDomainsDto {

    private String cursor;
    private List<WorkspaceActivityDomain> changedDomains;
}
