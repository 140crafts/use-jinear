package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.vo.task.TaskTagVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TaskTagVoConverterTest extends BaseTest {

    private static final String FIRST_TEAM_ID = "team-1";
    private static final String SECOND_TEAM_ID = "team-2";

    private TaskTagVoConverter taskTagVoConverter;
    private List<TeamMemberDto> memberships;

    @BeforeEach
    void setUp() {
        taskTagVoConverter = new TaskTagVoConverter();
        TeamMemberDto firstMembership = buildMembership(FIRST_TEAM_ID, "jin");
        TeamMemberDto secondMembership = buildMembership(SECOND_TEAM_ID, "ds-ticaret");
        memberships = List.of(firstMembership, secondMembership);
    }

    @Test
    void should_resolve_tag_of_member_team_to_its_team_id_and_number() {
        List<String> tags = List.of("jin-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getTeamId, TaskTagVo::getTeamTagNo).containsExactly(tuple(FIRST_TEAM_ID, 585));
    }

    @Test
    void should_split_at_last_hyphen_when_team_tag_has_a_hyphen() {
        List<String> tags = List.of("ds-ticaret-12");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getTeamId, TaskTagVo::getTeamTagNo).containsExactly(tuple(SECOND_TEAM_ID, 12));
    }

    @Test
    void should_match_lowercase_team_tag_when_tag_is_uppercase() {
        List<String> tags = List.of("JIN-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getTeamId).containsExactly(FIRST_TEAM_ID);
    }

    @Test
    void should_resolve_duplicate_tags_once() {
        List<String> tags = List.of("jin-585", "JIN-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).hasSize(1);
    }

    @Test
    void should_drop_tag_of_team_the_account_is_not_a_member_of() {
        List<String> tags = List.of("hidden-3", "jin-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getTeamId).containsExactly(FIRST_TEAM_ID);
    }

    @Test
    void should_give_empty_list_that_matches_no_task_when_all_tags_are_unknown() {
        List<String> tags = List.of("hidden-3");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).isEmpty();
    }

    @Test
    void should_give_no_filter_when_tags_are_missing() {
        List<TaskTagVo> taskTags = taskTagVoConverter.convert(null, memberships);

        assertThat(taskTags).isNull();
    }

    @Test
    void should_give_no_filter_when_tag_list_is_empty() {
        List<String> tags = List.of();

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).isNull();
    }

    @Test
    void should_keep_first_team_when_two_memberships_have_same_tag() {
        TeamMemberDto firstMembership = buildMembership(FIRST_TEAM_ID, "jin");
        TeamMemberDto duplicateTagMembership = buildMembership(SECOND_TEAM_ID, "jin");
        List<TeamMemberDto> membershipsWithSameTag = List.of(firstMembership, duplicateTagMembership);
        List<String> tags = List.of("jin-1");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, membershipsWithSameTag);

        assertThat(taskTags).extracting(TaskTagVo::getTeamId).containsExactly(FIRST_TEAM_ID);
    }

    private TeamMemberDto buildMembership(String teamId, String tag) {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(teamId);
        teamDto.setTag(tag);
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setTeamId(teamId);
        teamMemberDto.setTeam(teamDto);
        return teamMemberDto;
    }
}
