package co.jinear.core.model.dto.team.workflow;

import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.Getter;
import lombok.Setter;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
public class TeamWorkflowStatusDto {

    private String teamWorkflowStatusId;
    private String teamId;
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
