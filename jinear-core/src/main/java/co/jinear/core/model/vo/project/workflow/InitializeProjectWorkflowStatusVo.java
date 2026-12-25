package co.jinear.core.model.vo.project.workflow;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.*;

@ToString
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InitializeProjectWorkflowStatusVo {
    private String teamId;
    private String workspaceId;
    private ProjectWorkflowStateGroup workflowStateGroup;
    private String name;
}
