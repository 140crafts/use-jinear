package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.vo.task.TaskTagVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TaskTagVoConverterTest extends BaseTest {

    private static final String FIRST_PROJECT_ID = "project-1";
    private static final String SECOND_PROJECT_ID = "project-2";

    private TaskTagVoConverter taskTagVoConverter;
    private List<ProjectMemberDto> memberships;

    @BeforeEach
    void setUp() {
        taskTagVoConverter = new TaskTagVoConverter();
        ProjectMemberDto firstMembership = buildMembership(FIRST_PROJECT_ID, "jin");
        ProjectMemberDto secondMembership = buildMembership(SECOND_PROJECT_ID, "ds-ticaret");
        memberships = List.of(firstMembership, secondMembership);
    }

    @Test
    void should_resolve_tag_of_member_project_to_its_project_id_and_number() {
        List<String> tags = List.of("jin-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getProjectId, TaskTagVo::getProjectTagNo).containsExactly(tuple(FIRST_PROJECT_ID, 585));
    }

    @Test
    void should_split_at_last_hyphen_when_project_tag_has_a_hyphen() {
        List<String> tags = List.of("ds-ticaret-12");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getProjectId, TaskTagVo::getProjectTagNo).containsExactly(tuple(SECOND_PROJECT_ID, 12));
    }

    @Test
    void should_match_lowercase_project_tag_when_tag_is_uppercase() {
        List<String> tags = List.of("JIN-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getProjectId).containsExactly(FIRST_PROJECT_ID);
    }

    @Test
    void should_resolve_duplicate_tags_once() {
        List<String> tags = List.of("jin-585", "JIN-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).hasSize(1);
    }

    @Test
    void should_drop_tag_of_project_the_account_is_not_a_member_of() {
        List<String> tags = List.of("hidden-3", "jin-585");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, memberships);

        assertThat(taskTags).extracting(TaskTagVo::getProjectId).containsExactly(FIRST_PROJECT_ID);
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
    void should_keep_first_project_when_two_memberships_have_same_tag() {
        ProjectMemberDto firstMembership = buildMembership(FIRST_PROJECT_ID, "jin");
        ProjectMemberDto duplicateTagMembership = buildMembership(SECOND_PROJECT_ID, "jin");
        List<ProjectMemberDto> membershipsWithSameTag = List.of(firstMembership, duplicateTagMembership);
        List<String> tags = List.of("jin-1");

        List<TaskTagVo> taskTags = taskTagVoConverter.convert(tags, membershipsWithSameTag);

        assertThat(taskTags).extracting(TaskTagVo::getProjectId).containsExactly(FIRST_PROJECT_ID);
    }

    private ProjectMemberDto buildMembership(String projectId, String tag) {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(projectId);
        projectDto.setTag(tag);
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setProjectId(projectId);
        projectMemberDto.setProject(projectDto);
        return projectMemberDto;
    }
}
