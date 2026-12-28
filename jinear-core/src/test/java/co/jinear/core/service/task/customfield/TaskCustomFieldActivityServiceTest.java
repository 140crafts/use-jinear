package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TaskCustomFieldActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String FIELD_ID = "field-1";
    private static final String OPTION_ID = "option-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private TaskCustomFieldActivityService taskCustomFieldActivityService;

    @BeforeEach
    void setUp() {
        taskCustomFieldActivityService = new TaskCustomFieldActivityService(workspaceActivityService);
    }

    @Test
    void should_create_field_initialized_activity_with_name_as_new_state() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();

        taskCustomFieldActivityService.initializeTaskCustomFieldInitializedActivity(PERFORMED_BY, SESSION_ID, taskCustomFieldDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_INITIALIZED, FIELD_ID, null, "Priority");
    }

    @Test
    void should_create_field_initialized_activity_without_project_when_field_is_a_workspace_field() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();
        taskCustomFieldDto.setProjectId(null);

        taskCustomFieldActivityService.initializeTaskCustomFieldInitializedActivity(PERFORMED_BY, SESSION_ID, taskCustomFieldDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(FIELD_ID);
    }

    @Test
    void should_create_one_activity_for_each_changed_value_when_name_and_all_settings_are_different() {
        TaskCustomFieldDto taskCustomFieldDtoBeforeUpdate = buildProjectField();
        TaskCustomFieldDto taskCustomFieldDtoAfterUpdate = buildProjectField();
        taskCustomFieldDtoAfterUpdate.setName("Urgency");
        taskCustomFieldDtoAfterUpdate.setDescription("How urgent the task is");
        taskCustomFieldDtoAfterUpdate.setMembersCanAddOptions(true);
        taskCustomFieldDtoAfterUpdate.setMaxDecimalPlaces(2);
        taskCustomFieldDtoAfterUpdate.setRequired(true);
        taskCustomFieldDtoAfterUpdate.setShowOnCard(true);
        taskCustomFieldDtoAfterUpdate.setIcon(AppIconEnumType.ROCKET);
        taskCustomFieldDtoAfterUpdate.setIconColor("2863d9");

        taskCustomFieldActivityService.initializeTaskCustomFieldNameAndSettingsChangedActivities(PERFORMED_BY, SESSION_ID, taskCustomFieldDtoBeforeUpdate, taskCustomFieldDtoAfterUpdate);

        verify(workspaceActivityService, times(8)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = workspaceActivityCreateVoCaptor.getAllValues();
        assertThat(workspaceActivityCreateVos)
                .extracting(WorkspaceActivityCreateVo::getType, WorkspaceActivityCreateVo::getOldState, WorkspaceActivityCreateVo::getNewState)
                .containsExactly(
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_NAME_CHANGED, "Priority", "Urgency"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_DESCRIPTION_CHANGED, null, "How urgent the task is"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_MEMBERS_CAN_ADD_OPTIONS_CHANGED, "false", "true"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_MAX_DECIMAL_PLACES_CHANGED, null, "2"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_REQUIRED_CHANGED, "false", "true"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_SHOW_ON_CARD_CHANGED, "false", "true"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_ICON_CHANGED, null, "ROCKET"),
                        tuple(WorkspaceActivityType.TASK_CUSTOM_FIELD_ICON_COLOR_CHANGED, null, "2863d9"));
        assertThat(workspaceActivityCreateVos)
                .extracting(WorkspaceActivityCreateVo::getWorkspaceId, WorkspaceActivityCreateVo::getProjectId, WorkspaceActivityCreateVo::getRelatedObjectId, WorkspaceActivityCreateVo::getPerformedBy, WorkspaceActivityCreateVo::getPerformedBySessionId)
                .containsOnly(tuple(WORKSPACE_ID, PROJECT_ID, FIELD_ID, PERFORMED_BY, SESSION_ID));
    }

    @Test
    void should_create_only_required_changed_activity_when_only_required_is_different() {
        TaskCustomFieldDto taskCustomFieldDtoBeforeUpdate = buildProjectField();
        TaskCustomFieldDto taskCustomFieldDtoAfterUpdate = buildProjectField();
        taskCustomFieldDtoAfterUpdate.setRequired(true);

        taskCustomFieldActivityService.initializeTaskCustomFieldNameAndSettingsChangedActivities(PERFORMED_BY, SESSION_ID, taskCustomFieldDtoBeforeUpdate, taskCustomFieldDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_REQUIRED_CHANGED, FIELD_ID, "false", "true");
    }

    @Test
    void should_not_create_activity_when_name_and_settings_are_the_same() {
        TaskCustomFieldDto taskCustomFieldDtoBeforeUpdate = buildProjectField();
        TaskCustomFieldDto taskCustomFieldDtoAfterUpdate = buildProjectField();

        taskCustomFieldActivityService.initializeTaskCustomFieldNameAndSettingsChangedActivities(PERFORMED_BY, SESSION_ID, taskCustomFieldDtoBeforeUpdate, taskCustomFieldDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_field_order_changed_activity_about_the_project_when_project_own_fields_are_reordered() {
        taskCustomFieldActivityService.initializeTaskCustomFieldOrderChangedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, PROJECT_ID);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_ORDER_CHANGED, PROJECT_ID, null, null);
    }

    @Test
    void should_create_field_order_changed_activity_about_the_workspace_when_workspace_fields_are_reordered() {
        taskCustomFieldActivityService.initializeTaskCustomFieldOrderChangedActivity(PERFORMED_BY, SESSION_ID, WORKSPACE_ID, null);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(WorkspaceActivityType.TASK_CUSTOM_FIELD_ORDER_CHANGED);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isNull();
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
    }

    @Test
    void should_create_field_removed_activity_with_name_as_old_state() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();

        taskCustomFieldActivityService.initializeTaskCustomFieldRemovedActivity(PERFORMED_BY, SESSION_ID, taskCustomFieldDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_REMOVED, FIELD_ID, "Priority", null);
    }

    @Test
    void should_create_option_initialized_activity_about_the_option_with_label_as_new_state() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = buildOption("High", "E03131");

        taskCustomFieldActivityService.initializeTaskCustomFieldOptionInitializedActivity(PERFORMED_BY, SESSION_ID, taskCustomFieldDto, taskCustomFieldOptionDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_INITIALIZED, OPTION_ID, null, "High");
    }

    @Test
    void should_create_option_label_and_color_changed_activities_when_both_are_different() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();
        TaskCustomFieldOptionDto taskCustomFieldOptionDtoBeforeUpdate = buildOption("High", "E03131");
        TaskCustomFieldOptionDto taskCustomFieldOptionDtoAfterUpdate = buildOption("Urgent", null);

        taskCustomFieldActivityService.initializeTaskCustomFieldOptionLabelAndColorChangedActivities(PERFORMED_BY, SESSION_ID, taskCustomFieldDto, taskCustomFieldOptionDtoBeforeUpdate, taskCustomFieldOptionDtoAfterUpdate);

        verify(workspaceActivityService, times(2)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = workspaceActivityCreateVoCaptor.getAllValues();
        assertProjectFieldActivity(workspaceActivityCreateVos.get(0), WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_LABEL_CHANGED, OPTION_ID, "High", "Urgent");
        assertProjectFieldActivity(workspaceActivityCreateVos.get(1), WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_COLOR_CHANGED, OPTION_ID, "E03131", null);
    }

    @Test
    void should_not_create_activity_when_option_label_and_color_are_the_same() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();
        TaskCustomFieldOptionDto taskCustomFieldOptionDtoBeforeUpdate = buildOption("High", "E03131");
        TaskCustomFieldOptionDto taskCustomFieldOptionDtoAfterUpdate = buildOption("High", "E03131");

        taskCustomFieldActivityService.initializeTaskCustomFieldOptionLabelAndColorChangedActivities(PERFORMED_BY, SESSION_ID, taskCustomFieldDto, taskCustomFieldOptionDtoBeforeUpdate, taskCustomFieldOptionDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_option_order_changed_activity_about_the_field() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();

        taskCustomFieldActivityService.initializeTaskCustomFieldOptionOrderChangedActivity(PERFORMED_BY, SESSION_ID, taskCustomFieldDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_ORDER_CHANGED, FIELD_ID, null, null);
    }

    @Test
    void should_create_option_removed_activity_about_the_option_with_label_as_old_state() {
        TaskCustomFieldDto taskCustomFieldDto = buildProjectField();
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = buildOption("High", "E03131");

        taskCustomFieldActivityService.initializeTaskCustomFieldOptionRemovedActivity(PERFORMED_BY, SESSION_ID, taskCustomFieldDto, taskCustomFieldOptionDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertProjectFieldActivity(workspaceActivityCreateVo, WorkspaceActivityType.TASK_CUSTOM_FIELD_OPTION_REMOVED, OPTION_ID, "High", null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertProjectFieldActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String relatedObjectId, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(relatedObjectId);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private TaskCustomFieldDto buildProjectField() {
        TaskCustomFieldDto taskCustomFieldDto = new TaskCustomFieldDto();
        taskCustomFieldDto.setTaskCustomFieldId(FIELD_ID);
        taskCustomFieldDto.setWorkspaceId(WORKSPACE_ID);
        taskCustomFieldDto.setProjectId(PROJECT_ID);
        taskCustomFieldDto.setName("Priority");
        taskCustomFieldDto.setMembersCanAddOptions(false);
        taskCustomFieldDto.setRequired(false);
        taskCustomFieldDto.setShowOnCard(false);
        return taskCustomFieldDto;
    }

    private TaskCustomFieldOptionDto buildOption(String label, String color) {
        TaskCustomFieldOptionDto taskCustomFieldOptionDto = new TaskCustomFieldOptionDto();
        taskCustomFieldOptionDto.setTaskCustomFieldOptionId(OPTION_ID);
        taskCustomFieldOptionDto.setTaskCustomFieldId(FIELD_ID);
        taskCustomFieldOptionDto.setLabel(label);
        taskCustomFieldOptionDto.setColor(color);
        return taskCustomFieldOptionDto;
    }
}
