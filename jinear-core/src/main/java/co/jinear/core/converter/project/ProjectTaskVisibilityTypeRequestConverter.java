package co.jinear.core.converter.project;

import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class ProjectTaskVisibilityTypeRequestConverter implements Converter<String, ProjectTaskVisibilityType> {

    private static final String PREVIOUS_NAME_OF_VISIBLE_TO_ALL_PROJECT_MEMBERS = "VISIBLE_TO_ALL_TEAM_MEMBERS";

    @Override
    public ProjectTaskVisibilityType convert(String name) {
        if (PREVIOUS_NAME_OF_VISIBLE_TO_ALL_PROJECT_MEMBERS.equals(name)) {
            return ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS;
        }
        return ProjectTaskVisibilityType.valueOf(name);
    }
}
