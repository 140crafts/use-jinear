package co.jinear.core.model.dto.project.workflow;

import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.Getter;
import lombok.Setter;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
public class ProjectWorkflowStatusDto {

    private String projectWorkflowStatusId;
    private String projectId;
    private String workspaceId;
    private ProjectWorkflowStateGroup workflowStateGroup;
    private String name;
    private Integer order;
    @Nullable
    private AppIconEnumType icon;
    @Nullable
    private String iconColor;
    private Boolean editable;
    private Boolean removable;
}
