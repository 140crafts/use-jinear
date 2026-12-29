package co.jinear.core.model.enumtype.workspace;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceActivityTypeTest extends BaseTest {

    private static final List<WorkspaceActivityType> MEMBER_TYPES = List.of(
            WorkspaceActivityType.MEMBER_JOIN,
            WorkspaceActivityType.MEMBER_LEFT,
            WorkspaceActivityType.MEMBER_REMOVED,
            WorkspaceActivityType.MEMBER_REQUESTED_ACCESS,
            WorkspaceActivityType.PROJECT_MEMBER_ADDED,
            WorkspaceActivityType.PROJECT_MEMBER_JOINED,
            WorkspaceActivityType.PROJECT_MEMBER_LEFT,
            WorkspaceActivityType.PROJECT_MEMBER_REMOVED,
            WorkspaceActivityType.WORKSPACE_MEMBER_JOINED,
            WorkspaceActivityType.WORKSPACE_MEMBER_LEFT,
            WorkspaceActivityType.WORKSPACE_MEMBER_REMOVED,
            WorkspaceActivityType.WORKSPACE_OWNERSHIP_TRANSFERRED
    );
    private static final List<WorkspaceActivityType> PROJECT_TYPES = List.of(
            WorkspaceActivityType.PROJECT_INITIALIZED,
            WorkspaceActivityType.PROJECT_TASK_VISIBILITY_TYPE_CHANGED,
            WorkspaceActivityType.PROJECT_STATE_CHANGED,
            WorkspaceActivityType.PROJECT_ICON_CHANGED,
            WorkspaceActivityType.PROJECT_ICON_COLOR_CHANGED,
            WorkspaceActivityType.PROJECT_PROFILE_PICTURE_CHANGED,
            WorkspaceActivityType.PROJECT_COVER_IMAGE_CHANGED
    );
    private static final List<WorkspaceActivityType> TASK_BOARD_TYPES = List.of(
            WorkspaceActivityType.TASK_BOARD_ENTRY_INIT,
            WorkspaceActivityType.TASK_BOARD_ENTRY_REMOVED,
            WorkspaceActivityType.TASK_BOARD_ENTRY_ORDER_CHANGE,
            WorkspaceActivityType.TASK_BOARD_INITIALIZED,
            WorkspaceActivityType.TASK_BOARD_TITLE_CHANGED,
            WorkspaceActivityType.TASK_BOARD_DUE_DATE_CHANGED,
            WorkspaceActivityType.TASK_BOARD_STATE_CHANGED,
            WorkspaceActivityType.TASK_BOARD_COLOR_CHANGED
    );
    private static final List<WorkspaceActivityType> NOTE_TYPES = List.of(
            WorkspaceActivityType.NOTE_INITIALIZED,
            WorkspaceActivityType.NOTE_TITLE_CHANGED,
            WorkspaceActivityType.NOTE_NOTEBOOK_CHANGED,
            WorkspaceActivityType.NOTE_PARENT_NOTE_CHANGED,
            WorkspaceActivityType.NOTE_DELETED,
            WorkspaceActivityType.NOTE_TAG_INITIALIZED,
            WorkspaceActivityType.NOTE_TAG_NAME_CHANGED,
            WorkspaceActivityType.NOTE_TAG_COLOR_CHANGED,
            WorkspaceActivityType.NOTE_TAG_DELETED,
            WorkspaceActivityType.NOTE_TAG_ASSIGNED,
            WorkspaceActivityType.NOTE_TAG_UNASSIGNED
    );
    private static final List<WorkspaceActivityType> NOTEBOOK_TYPES = List.of(
            WorkspaceActivityType.NOTEBOOK_INITIALIZED,
            WorkspaceActivityType.NOTEBOOK_TITLE_CHANGED,
            WorkspaceActivityType.NOTEBOOK_DESCRIPTION_CHANGED,
            WorkspaceActivityType.NOTEBOOK_VISIBILITY_CHANGED,
            WorkspaceActivityType.NOTEBOOK_DELETED,
            WorkspaceActivityType.NOTEBOOK_MEMBER_ADDED,
            WorkspaceActivityType.NOTEBOOK_MEMBER_REMOVED
    );
    private static final List<WorkspaceActivityType> TOPIC_TYPES = List.of(
            WorkspaceActivityType.TOPIC_INITIALIZED,
            WorkspaceActivityType.TOPIC_NAME_CHANGED,
            WorkspaceActivityType.TOPIC_TAG_CHANGED,
            WorkspaceActivityType.TOPIC_COLOR_CHANGED,
            WorkspaceActivityType.TOPIC_DELETED
    );
    private static final List<WorkspaceActivityType> PROJECT_WORKFLOW_STATUS_TYPES = List.of(
            WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_INITIALIZED,
            WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_NAME_CHANGED,
            WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_CHANGED,
            WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ICON_COLOR_CHANGED,
            WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_ORDER_CHANGED,
            WorkspaceActivityType.PROJECT_WORKFLOW_STATUS_REMOVED
    );
    private static final List<WorkspaceActivityType> TASK_QUICK_FILTER_TYPES = List.of(
            WorkspaceActivityType.TASK_QUICK_FILTER_INITIALIZED,
            WorkspaceActivityType.TASK_QUICK_FILTER_NAME_CHANGED,
            WorkspaceActivityType.TASK_QUICK_FILTER_CRITERIA_CHANGED,
            WorkspaceActivityType.TASK_QUICK_FILTER_IS_HIDDEN_CHANGED,
            WorkspaceActivityType.TASK_QUICK_FILTER_ORDER_CHANGED,
            WorkspaceActivityType.TASK_QUICK_FILTER_REMOVED
    );
    private static final List<WorkspaceActivityType> TASK_CUSTOM_FIELD_TYPES = List.of(
            WorkspaceActivityType.TASK_CUSTOM_FIELD_INITIALIZED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_NAME_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_DESCRIPTION_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_MEMBERS_CAN_ADD_OPTIONS_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_MAX_DECIMAL_PLACES_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_REQUIRED_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_SHOW_ON_CARD_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_ICON_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_ICON_COLOR_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_ORDER_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_REMOVED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_INITIALIZED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_LABEL_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_COLOR_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_ORDER_CHANGED,
            WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_REMOVED
    );
    private static final List<WorkspaceActivityType> MATERIAL_TYPES = List.of(
            WorkspaceActivityType.MATERIAL_FOLDER_INITIALIZED,
            WorkspaceActivityType.MATERIAL_FILE_UPLOAD_COMPLETED,
            WorkspaceActivityType.MATERIAL_NAME_CHANGED,
            WorkspaceActivityType.MATERIAL_PARENT_MATERIAL_CHANGED,
            WorkspaceActivityType.MATERIAL_ACCESS_TYPE_CHANGED,
            WorkspaceActivityType.MATERIAL_DELETED,
            WorkspaceActivityType.MATERIAL_ACCESS_GIVEN,
            WorkspaceActivityType.MATERIAL_ACCESS_REVOKED
    );

    @Test
    void should_put_member_project_member_and_workspace_member_types_in_member_domain() {
        assertThat(MEMBER_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.MEMBER);
    }

    @Test
    void should_put_project_types_in_project_domain() {
        assertThat(PROJECT_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.PROJECT);
    }

    @Test
    void should_put_task_board_entry_types_in_task_board_domain() {
        assertThat(TASK_BOARD_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TASK_BOARD);
    }

    @Test
    void should_put_note_and_note_tag_types_in_note_domain() {
        assertThat(NOTE_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.NOTE);
    }

    @Test
    void should_put_notebook_types_in_notebook_domain() {
        assertThat(NOTEBOOK_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.NOTEBOOK);
    }

    @Test
    void should_put_topic_types_in_topic_domain() {
        assertThat(TOPIC_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TOPIC);
    }

    @Test
    void should_put_project_workflow_status_types_in_project_workflow_status_domain() {
        assertThat(PROJECT_WORKFLOW_STATUS_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.PROJECT_WORKFLOW_STATUS);
    }

    @Test
    void should_put_task_custom_field_types_in_task_custom_field_domain() {
        assertThat(TASK_CUSTOM_FIELD_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TASK_CUSTOM_FIELD);
    }

    @Test
    void should_put_task_quick_filter_types_in_task_quick_filter_domain() {
        assertThat(TASK_QUICK_FILTER_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TASK_QUICK_FILTER);
    }

    @Test
    void should_put_material_types_in_material_domain() {
        assertThat(MATERIAL_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.MATERIAL);
    }

    @Test
    void should_put_every_other_type_in_task_domain() {
        List<WorkspaceActivityType> typesOutsideOtherDomains = Arrays.stream(WorkspaceActivityType.values())
                .filter(type -> !MEMBER_TYPES.contains(type))
                .filter(type -> !PROJECT_TYPES.contains(type))
                .filter(type -> !TASK_BOARD_TYPES.contains(type))
                .filter(type -> !NOTE_TYPES.contains(type))
                .filter(type -> !NOTEBOOK_TYPES.contains(type))
                .filter(type -> !MATERIAL_TYPES.contains(type))
                .filter(type -> !TOPIC_TYPES.contains(type))
                .filter(type -> !PROJECT_WORKFLOW_STATUS_TYPES.contains(type))
                .filter(type -> !TASK_CUSTOM_FIELD_TYPES.contains(type))
                .filter(type -> !TASK_QUICK_FILTER_TYPES.contains(type))
                .toList();

        assertThat(typesOutsideOtherDomains)
                .isNotEmpty()
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TASK);
    }
}
