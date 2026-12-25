package co.jinear.core.model.enumtype.workspace;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum WorkspaceActivityDomain {
    MEMBER,
    TASK,
    TASK_BOARD,
    NOTE,
    NOTEBOOK,
    MATERIAL,
    TOPIC,
    @JsonProperty("TEAM_WORKFLOW_STATUS")
    PROJECT_WORKFLOW_STATUS,
    TASK_CUSTOM_FIELD,
    @JsonProperty("TEAM")
    PROJECT
}
