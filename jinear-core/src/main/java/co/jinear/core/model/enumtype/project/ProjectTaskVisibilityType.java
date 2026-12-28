package co.jinear.core.model.enumtype.project;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectTaskVisibilityType {
    VISIBLE_TO_ALL_PROJECT_MEMBERS(0),
    OWNER_ASSIGNEE_AND_ADMINS(1);

    private final int value;
}
