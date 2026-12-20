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
    void should_put_every_other_type_in_task_domain() {
        List<WorkspaceActivityType> typesOutsideMemberAndTaskBoard = Arrays.stream(WorkspaceActivityType.values())
                .filter(type -> !MEMBER_TYPES.contains(type))
                .filter(type -> !TASK_BOARD_TYPES.contains(type))
                .toList();

        assertThat(typesOutsideMemberAndTaskBoard)
                .isNotEmpty()
                .extracting(WorkspaceActivityType::getDomain)
                .containsOnly(WorkspaceActivityDomain.TASK);
    }
}
