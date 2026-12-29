package co.jinear.core.model.request.project;

import co.jinear.core.model.request.BaseRequest;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProjectWorkflowStatusNameChangeRequest extends BaseRequest {
    private String name;
}
