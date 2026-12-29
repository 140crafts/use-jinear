package co.jinear.core.service.note.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class NotebookActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String MEMBER_ACCOUNT_ID = "account-2";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private NotebookActivityService notebookActivityService;

    @BeforeEach
    void setUp() {
        notebookActivityService = new NotebookActivityService(workspaceActivityService);
    }

    @Test
    void should_create_notebook_initialized_activity_with_title_as_new_state() {
        NotebookDto notebookDto = buildNotebook("Engineering", "Project notes", NotebookVisibilityType.SHARED);

        notebookActivityService.initializeNotebookInitializedActivity(PERFORMED_BY, SESSION_ID, notebookDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_INITIALIZED, NOTEBOOK_ID, null, "Engineering");
    }

    @Test
    void should_create_one_activity_for_each_of_title_description_and_visibility_when_all_of_them_change() {
        NotebookDto notebookDtoBeforeUpdate = buildNotebook("Old title", "Old description", NotebookVisibilityType.SHARED);
        NotebookDto notebookDtoAfterUpdate = buildNotebook("New title", "New description", NotebookVisibilityType.PRIVATE);

        notebookActivityService.initializeNotebookTitleDescriptionAndVisibilityChangedActivities(PERFORMED_BY, SESSION_ID, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);

        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = captureActivities(3);
        WorkspaceActivityCreateVo titleChangedActivity = workspaceActivityCreateVos.get(0);
        WorkspaceActivityCreateVo descriptionChangedActivity = workspaceActivityCreateVos.get(1);
        WorkspaceActivityCreateVo visibilityChangedActivity = workspaceActivityCreateVos.get(2);
        assertNotebookActivity(titleChangedActivity, WorkspaceActivityType.NOTEBOOK_TITLE_CHANGED, NOTEBOOK_ID, "Old title", "New title");
        assertNotebookActivity(descriptionChangedActivity, WorkspaceActivityType.NOTEBOOK_DESCRIPTION_CHANGED, NOTEBOOK_ID, "Old description", "New description");
        assertNotebookActivity(visibilityChangedActivity, WorkspaceActivityType.NOTEBOOK_VISIBILITY_CHANGED, NOTEBOOK_ID, "SHARED", "PRIVATE");
    }

    @Test
    void should_create_only_title_changed_activity_when_only_title_changes() {
        NotebookDto notebookDtoBeforeUpdate = buildNotebook("Old title", "Project notes", NotebookVisibilityType.SHARED);
        NotebookDto notebookDtoAfterUpdate = buildNotebook("New title", "Project notes", NotebookVisibilityType.SHARED);

        notebookActivityService.initializeNotebookTitleDescriptionAndVisibilityChangedActivities(PERFORMED_BY, SESSION_ID, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_TITLE_CHANGED, NOTEBOOK_ID, "Old title", "New title");
    }

    @Test
    void should_create_description_changed_activity_without_new_state_when_description_is_removed() {
        NotebookDto notebookDtoBeforeUpdate = buildNotebook("Engineering", "Project notes", NotebookVisibilityType.SHARED);
        NotebookDto notebookDtoAfterUpdate = buildNotebook("Engineering", null, NotebookVisibilityType.SHARED);

        notebookActivityService.initializeNotebookTitleDescriptionAndVisibilityChangedActivities(PERFORMED_BY, SESSION_ID, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_DESCRIPTION_CHANGED, NOTEBOOK_ID, "Project notes", null);
    }

    @Test
    void should_create_visibility_changed_activity_without_old_state_when_notebook_had_no_visibility() {
        NotebookDto notebookDtoBeforeUpdate = buildNotebook("Engineering", "Project notes", null);
        NotebookDto notebookDtoAfterUpdate = buildNotebook("Engineering", "Project notes", NotebookVisibilityType.PRIVATE);

        notebookActivityService.initializeNotebookTitleDescriptionAndVisibilityChangedActivities(PERFORMED_BY, SESSION_ID, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_VISIBILITY_CHANGED, NOTEBOOK_ID, null, "PRIVATE");
    }

    @Test
    void should_not_create_any_activity_when_update_changes_nothing() {
        NotebookDto notebookDtoBeforeUpdate = buildNotebook("Engineering", "Project notes", NotebookVisibilityType.SHARED);
        NotebookDto notebookDtoAfterUpdate = buildNotebook("Engineering", "Project notes", NotebookVisibilityType.SHARED);

        notebookActivityService.initializeNotebookTitleDescriptionAndVisibilityChangedActivities(PERFORMED_BY, SESSION_ID, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_notebook_deleted_activity_with_title_as_old_state() {
        NotebookDto notebookDtoBeforeDelete = buildNotebook("Engineering", "Project notes", NotebookVisibilityType.SHARED);

        notebookActivityService.initializeNotebookDeletedActivity(PERFORMED_BY, SESSION_ID, notebookDtoBeforeDelete);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_DELETED, NOTEBOOK_ID, "Engineering", null);
    }

    @Test
    void should_create_notebook_member_added_activity_related_to_the_member_account() {
        notebookActivityService.initializeNotebookMemberAddedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, NOTEBOOK_ID, MEMBER_ACCOUNT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_MEMBER_ADDED, MEMBER_ACCOUNT_ID, null, null);
    }

    @Test
    void should_create_notebook_member_removed_activity_related_to_the_member_account() {
        notebookActivityService.initializeNotebookMemberRemovedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, NOTEBOOK_ID, MEMBER_ACCOUNT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertNotebookActivity(workspaceActivityCreateVo, WorkspaceActivityType.NOTEBOOK_MEMBER_REMOVED, MEMBER_ACCOUNT_ID, null, null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private List<WorkspaceActivityCreateVo> captureActivities(int count) {
        verify(workspaceActivityService, times(count)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getAllValues();
    }

    private void assertNotebookActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String relatedObjectId, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getNotebookId()).isEqualTo(NOTEBOOK_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(relatedObjectId);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getNoteId()).isNull();
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
    }

    private NotebookDto buildNotebook(String title, String description, NotebookVisibilityType visibility) {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(NOTEBOOK_ID);
        notebookDto.setWorkspaceId(WORKSPACE_ID);
        notebookDto.setTitle(title);
        notebookDto.setDescription(description);
        notebookDto.setVisibility(visibility);
        return notebookDto;
    }
}
