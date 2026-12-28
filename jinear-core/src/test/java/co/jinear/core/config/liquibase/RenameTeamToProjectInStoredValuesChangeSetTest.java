package co.jinear.core.config.liquibase;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import static org.assertj.core.api.Assertions.assertThat;

class RenameTeamToProjectInStoredValuesChangeSetTest {

    private static final String CHANGELOG_PATH = "db/changelog/changes/changelog-v30.xml";
    private static final String CHANGESET_ID = "jin-687-rename-team-to-project-in-stored-values";

    private EmbeddedDatabase database;
    private JdbcTemplate jdbcTemplate;

    // The shared test schema has a check constraint for each enum column, so it refuses the previous names. The real database has no such constraint.
    @BeforeEach
    void setUp() {
        database = new EmbeddedDatabaseBuilder()
                .generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2)
                .build();
        jdbcTemplate = new JdbcTemplate(database);
        jdbcTemplate.execute("create table workspace_activity (activity_type varchar(255), old_state varchar(255), new_state varchar(255))");
        jdbcTemplate.execute("create table project (join_method varchar(255))");
        jdbcTemplate.execute("create table locale_string (string_type varchar(255))");
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void should_rename_only_activity_types_that_start_with_team() throws Exception {
        insertActivity("TEAM_INITIALIZED", null, "Design");
        insertActivity("TEAM_WORKFLOW_STATUS_ICON_COLOR_CHANGED", "FF0000", "00FF00");
        insertActivity("TASK_INITIALIZED", null, null);

        runChangeSetSql();

        assertThat(jdbcTemplate.queryForList("select activity_type from workspace_activity", String.class))
                .containsExactlyInAnyOrder("PROJECT_INITIALIZED", "PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED", "TASK_INITIALIZED");
    }

    @Test
    void should_rename_visibility_in_states_of_visibility_activities() throws Exception {
        insertActivity("TEAM_TASK_VISIBILITY_TYPE_CHANGED", "VISIBLE_TO_ALL_TEAM_MEMBERS", "OWNER_ASSIGNEE_AND_ADMINS");

        runChangeSetSql();

        assertThat(jdbcTemplate.queryForMap("select old_state, new_state from workspace_activity"))
                .containsEntry("old_state", "VISIBLE_TO_ALL_PROJECT_MEMBERS")
                .containsEntry("new_state", "OWNER_ASSIGNEE_AND_ADMINS");
    }

    @Test
    void should_keep_text_of_people_in_states_of_other_activities() throws Exception {
        insertActivity("TEAM_INITIALIZED", null, "VISIBLE_TO_ALL_TEAM_MEMBERS");

        runChangeSetSql();

        assertThat(jdbcTemplate.queryForObject("select new_state from workspace_activity", String.class))
                .isEqualTo("VISIBLE_TO_ALL_TEAM_MEMBERS");
    }

    @Test
    void should_rename_join_method_of_projects_that_admins_fill() throws Exception {
        jdbcTemplate.update("insert into project (join_method) values ('FROM_TEAM_ADMIN'), ('ON_DEMAND')");

        runChangeSetSql();

        assertThat(jdbcTemplate.queryForList("select join_method from project", String.class))
                .containsExactlyInAnyOrder("FROM_PROJECT_ADMIN", "ON_DEMAND");
    }

    @Test
    void should_rename_types_of_workflow_status_texts() throws Exception {
        jdbcTemplate.update("insert into locale_string (string_type) values ('TEAM_WORKFLOW_STATUS_BACKLOG'), ('TASK_REMINDER_TITLE')");

        runChangeSetSql();

        assertThat(jdbcTemplate.queryForList("select string_type from locale_string", String.class))
                .containsExactlyInAnyOrder("PROJECT_WORKFLOW_STATUS_BACKLOG", "TASK_REMINDER_TITLE");
    }

    private void insertActivity(String activityType, String oldState, String newState) {
        jdbcTemplate.update("insert into workspace_activity (activity_type, old_state, new_state) values (?, ?, ?)", activityType, oldState, newState);
    }

    private void runChangeSetSql() throws Exception {
        ChangeSetSqlReader.readStatements(CHANGELOG_PATH, CHANGESET_ID).forEach(jdbcTemplate::execute);
    }
}
