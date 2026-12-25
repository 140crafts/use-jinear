package co.jinear.core.converter.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamTaskVisibilityTypeRequestConverterTest extends BaseTest {

    private final TeamTaskVisibilityTypeRequestConverter converter = new TeamTaskVisibilityTypeRequestConverter();

    @ParameterizedTest
    @EnumSource(TeamTaskVisibilityType.class)
    void should_convert_name_of_every_type(TeamTaskVisibilityType taskVisibilityType) {
        TeamTaskVisibilityType result = converter.convert(taskVisibilityType.name());

        assertThat(result).isEqualTo(taskVisibilityType);
    }

    @Test
    void should_convert_previous_name_of_visible_to_all_project_members() {
        TeamTaskVisibilityType result = converter.convert("VISIBLE_TO_ALL_TEAM_MEMBERS");

        assertThat(result).isEqualTo(TeamTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
    }

    @Test
    void should_refuse_unknown_name() {
        assertThatThrownBy(() -> converter.convert("VISIBLE_TO_NOBODY"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
