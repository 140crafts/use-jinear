package co.jinear.core.model.vo.workspace;

import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Builder
@Getter
@Setter
@ToString
public class WorkspaceActivityCreateVo {
    private String workspaceId;
    private String projectId;
    private String taskId;
    private String boardId;
    private String notebookId;
    private String noteId;
    private String materialId;
    private String performedBy;
    private String performedBySessionId;
    private String relatedObjectId;
    private WorkspaceActivityType type;
    private String oldState;
    private String newState;
}
