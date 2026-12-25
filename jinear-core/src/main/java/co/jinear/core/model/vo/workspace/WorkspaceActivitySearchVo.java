package co.jinear.core.model.vo.workspace;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@ToString
public class WorkspaceActivitySearchVo {

    private String workspaceId;
    private String accountIdPerspective;
    private boolean accountWorkspaceAdminOrOwner;
    private List<ProjectMemberDto> projectMembershipsOfAccount;
    private Date createdDateAfter;
    private String performedBySessionIdToLeaveOut;
}
