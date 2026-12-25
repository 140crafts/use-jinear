package co.jinear.core.converter.team;

import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class TeamTaskVisibilityTypeRequestConverter implements Converter<String, TeamTaskVisibilityType> {

    private static final String PREVIOUS_NAME_OF_VISIBLE_TO_ALL_PROJECT_MEMBERS = "VISIBLE_TO_ALL_TEAM_MEMBERS";

    @Override
    public TeamTaskVisibilityType convert(String name) {
        if (PREVIOUS_NAME_OF_VISIBLE_TO_ALL_PROJECT_MEMBERS.equals(name)) {
            return TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS;
        }
        return TeamTaskVisibilityType.valueOf(name);
    }
}
