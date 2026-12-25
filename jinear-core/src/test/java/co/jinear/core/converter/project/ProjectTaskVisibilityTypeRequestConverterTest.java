package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectTaskVisibilityTypeRequestConverterTest extends BaseTest {

    private final ProjectTaskVisibilityTypeRequestConverter converter = new ProjectTaskVisibilityTypeRequestConverter();

    @ParameterizedTest
    @EnumSource(ProjectTaskVisibilityType.class)
    void should_convert_name_of_every_type(ProjectTaskVisibilityType taskVisibilityType) {
        ProjectTaskVisibilityType result = converter.convert(taskVisibilityType.name());

        assertThat(result).isEqualTo(taskVisibilityType);
    }

    @Test
    void should_convert_previous_name_of_visible_to_all_project_members() {
        ProjectTaskVisibilityType result = converter.convert("VISIBLE_TO_ALL_TEAM_MEMBERS");

        assertThat(result).isEqualTo(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
    }

    @Test
    void should_refuse_unknown_name() {
        assertThatThrownBy(() -> converter.convert("VISIBLE_TO_NOBODY"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
