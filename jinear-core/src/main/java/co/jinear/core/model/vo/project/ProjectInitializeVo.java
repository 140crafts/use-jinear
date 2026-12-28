package co.jinear.core.model.vo.project;

import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class ProjectInitializeVo {

    private String initializedBy;
    private String workspaceId;
    private String name;
    private String username;
    private String tag;
    private ProjectVisibilityType visibility;
    private ProjectJoinMethodType joinMethod;
    private ProjectTaskVisibilityType taskVisibility;
    private ProjectStateType projectState = ProjectStateType.ACTIVE;
    private LocaleType locale;
}
