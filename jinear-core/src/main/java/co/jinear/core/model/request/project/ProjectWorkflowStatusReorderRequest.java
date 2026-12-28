package co.jinear.core.model.request.project;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ProjectWorkflowStatusReorderRequest extends BaseRequest {
    @NotNull
    private ProjectWorkflowStateGroup workflowStateGroup;
    @NotEmpty
    private List<String> orderedProjectWorkflowStatusIds;
}
