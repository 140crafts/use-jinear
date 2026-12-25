package co.jinear.core.model.enumtype.project;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum ProjectJoinMethodType {
    SYNC_MEMBERS_WITH_WORKSPACE,
    ON_DEMAND,
    @JsonProperty("FROM_TEAM_ADMIN")
    FROM_PROJECT_ADMIN
}
