package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.material.MaterialSearchContentFilterType;
import co.jinear.core.model.enumtype.material.MaterialSearchSortType;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.request.material.MaterialSearchRequest;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.request.workspace.WorkspacePrefetchMaterialFilterRequest;
import co.jinear.core.model.request.workspace.WorkspacePrefetchTimespanRequest;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspacePrefetchRequestConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PROJECT_ID = "project-1";
    private static final String NOTEBOOK_ID = "notebook-1";

    private final WorkspacePrefetchRequestConverter converter = new WorkspacePrefetchRequestConverter();

    @Test
    void should_map_activity_filter() {
        WorkspaceActivityFilterRequest result = converter.mapActivityFilter(WORKSPACE_ID);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getProjectIdList()).isNull();
    }

    @Test
    void should_map_assigned_task_filter() {
        TaskFilterRequest result = converter.mapAssignedTaskFilter(WORKSPACE_ID, ACCOUNT_ID);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getAssigneeIds()).containsExactly(ACCOUNT_ID);
        assertThat(result.getProjectIdList()).isNull();
    }

    @Test
    void should_map_project_task_filter() {
        TaskFilterRequest result = converter.mapProjectTaskFilter(WORKSPACE_ID, PROJECT_ID);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getProjectIdList()).containsExactly(PROJECT_ID);
        assertThat(result.getAssigneeIds()).isNull();
    }

    @Test
    void should_map_calendar_event_filter_with_empty_lists_and_timespan() {
        ZonedDateTime timespanStart = ZonedDateTime.parse("2026-01-01T00:00:00Z");
        ZonedDateTime timespanEnd = ZonedDateTime.parse("2026-02-01T00:00:00Z");
        WorkspacePrefetchTimespanRequest timespan = new WorkspacePrefetchTimespanRequest();
        timespan.setTimespanStart(timespanStart);
        timespan.setTimespanEnd(timespanEnd);

        CalendarEventFilterRequest result = converter.mapCalendarEventFilter(WORKSPACE_ID, timespan);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTaskboardIds()).isEmpty();
        assertThat(result.getAssigneeIds()).isEmpty();
        assertThat(result.getCollaboratorIds()).isEmpty();
        assertThat(result.getWorkflowStatusIdList()).isEmpty();
        assertThat(result.getTimespanStart()).isEqualTo(timespanStart);
        assertThat(result.getTimespanEnd()).isEqualTo(timespanEnd);
    }

    @Test
    void should_map_note_filter_with_notebook() {
        NoteFilterRequest result = converter.mapNoteFilter(WORKSPACE_ID, NOTEBOOK_ID);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getNotebookId()).isEqualTo(NOTEBOOK_ID);
    }

    @Test
    void should_map_note_filter_without_notebook() {
        NoteFilterRequest result = converter.mapNoteFilter(WORKSPACE_ID, null);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getNotebookId()).isNull();
    }

    @Test
    void should_map_material_search() {
        WorkspacePrefetchMaterialFilterRequest materialFilter = new WorkspacePrefetchMaterialFilterRequest();
        materialFilter.setMaterialSearchSortType(MaterialSearchSortType.NAME_ASC);
        materialFilter.setMaterialSearchContentFilterType(MaterialSearchContentFilterType.DOC);

        MaterialSearchRequest result = converter.mapMaterialSearch(WORKSPACE_ID, materialFilter);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getMaterialSearchSortType()).isEqualTo(MaterialSearchSortType.NAME_ASC);
        assertThat(result.getMaterialSearchContentFilterType()).isEqualTo(MaterialSearchContentFilterType.DOC);
    }
}
