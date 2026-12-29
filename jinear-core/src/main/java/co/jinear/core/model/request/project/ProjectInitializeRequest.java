package co.jinear.core.model.request.project;

import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProjectInitializeRequest extends BaseRequest {
    @NotBlank
    private String workspaceId;
    @NotBlank
    private String name;
    @NotBlank
    private String username;
    @NotBlank
    private String tag;
    private ProjectVisibilityType visibility = ProjectVisibilityType.VISIBLE;
    private ProjectJoinMethodType joinMethod = ProjectJoinMethodType.FROM_PROJECT_ADMIN;
    private ProjectTaskVisibilityType taskVisibility = ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS;
}
