package co.jinear.core.model.dto.workspace;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import lombok.Getter;
import lombok.Setter;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
public class WorkspaceDisplayPreferenceDto {

    private String accountId;
    @Nullable
    private String preferredWorkspaceId;
    @Nullable
    private String preferredProjectId;
    @Nullable
    private WorkspaceDto workspace;
    @Nullable
    private ProjectDto project;
    @Nullable
    private WorkspaceAccountRoleType workspaceRole;
    @Nullable
    private ProjectMemberRoleType projectRole;
}
