package co.jinear.core.model.request.project;

import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddProjectMemberRequest extends BaseRequest {

    @NotBlank
    private String accountId;
    @NotBlank
    private String projectId;
    @NotNull
    private ProjectMemberRoleType role;
}
