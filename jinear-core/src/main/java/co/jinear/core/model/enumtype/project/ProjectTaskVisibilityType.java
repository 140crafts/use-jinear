package co.jinear.core.model.enumtype.project;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectTaskVisibilityType {

    @JsonProperty("VISIBLE_TO_ALL_TEAM_MEMBERS")
    VISIBLE_TO_ALL_PROJECT_MEMBERS(0),
    OWNER_ASSIGNEE_AND_ADMINS(1);

    private final int value;
}
