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
            WorkspaceActivityType.MEMBER_REQUESTED_ACCESS
    );
    private static final List<WorkspaceActivityType> TASK_BOARD_TYPES = List.of(
            WorkspaceActivityType.TASK_BOARD_ENTRY_INIT,
            WorkspaceActivityType.TASK_BOARD_ENTRY_REMOVED,
            WorkspaceActivityType.TASK_BOARD_ENTRY_ORDER_CHANGE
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

    @Test
    void should_put_member_types_in_member_domain() {
        assertThat(MEMBER_TYPES)
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.MEMBER);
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
    void should_put_every_other_type_in_task_domain() {
        List<WorkspaceActivityType> typesOutsideOtherDomains = Arrays.stream(WorkspaceActivityType.values())
                .filter(type -> !MEMBER_TYPES.contains(type))
                .filter(type -> !TASK_BOARD_TYPES.contains(type))
                .filter(type -> !NOTE_TYPES.contains(type))
                .filter(type -> !NOTEBOOK_TYPES.contains(type))
                .toList();

        assertThat(typesOutsideOtherDomains)
                .isNotEmpty()
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TASK);
    }
}
