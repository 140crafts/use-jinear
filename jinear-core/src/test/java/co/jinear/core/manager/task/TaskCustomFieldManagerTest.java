package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldOptionRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldReorderRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldListingResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldOptionResponse;
import co.jinear.core.model.response.task.customfield.TaskCustomFieldResponse;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldActivityService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOptionRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldOptionService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldDefinitionValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskCustomFieldManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String FIELD_ID = "field-1";
    private static final String OPTION_ID = "option-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private TaskCustomFieldAccessValidator taskCustomFieldAccessValidator;
    @Mock
    private TaskCustomFieldDefinitionValidator taskCustomFieldDefinitionValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    @Mock
    private TaskCustomFieldService taskCustomFieldService;
    @Mock
    private TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    @Mock
    private TaskCustomFieldOptionService taskCustomFieldOptionService;
    @Mock
    private TaskCustomFieldVoConverter taskCustomFieldVoConverter;
    @Mock
    private TaskCustomFieldActivityService taskCustomFieldActivityService;

    private TaskCustomFieldManager manager;

    @BeforeEach
    void setUp() {
        manager = new TaskCustomFieldManager(
                sessionInfoService,
                workspaceValidator,
                projectAccessValidator,
                taskCustomFieldAccessValidator,
                taskCustomFieldDefinitionValidator,
                projectRetrieveService,
                taskCustomFieldRetrieveService,
                taskCustomFieldService,
                taskCustomFieldOptionRetrieveService,
                taskCustomFieldOptionService,
                taskCustomFieldVoConverter,
                taskCustomFieldActivityService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_list_workspace_and_project_fields_combined_after_project_access_is_validated() {
        ProjectDto projectDto = project();
        TaskCustomFieldDto fieldDto = field();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID)).thenReturn(List.of(fieldDto));

        TaskCustomFieldListingResponse response = manager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(PROJECT_ID);

        assertThat(response.getTaskCustomFieldDtoList()).containsExactly(fieldDto);
        InOrder inOrder = Mockito.inOrder(projectRetrieveService, projectAccessValidator, taskCustomFieldRetrieveService);
        inOrder.verify(projectRetrieveService).retrieveProject(PROJECT_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, projectDto);
        inOrder.verify(taskCustomFieldRetrieveService).retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_listing_combined_fields_without_project_access() {
        ProjectDto projectDto = project();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(projectDto);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, projectDto);

        assertThatThrownBy(() -> manager.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(PROJECT_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldRetrieveService);
    }

    @Test
    void should_list_workspace_fields_only_after_workspace_access_is_validated() {
        TaskCustomFieldDto fieldDto = field();
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID)).thenReturn(List.of(fieldDto));

        TaskCustomFieldListingResponse response = manager.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID);

        assertThat(response.getTaskCustomFieldDtoList()).containsExactly(fieldDto);
        InOrder inOrder = Mockito.inOrder(workspaceValidator, taskCustomFieldRetrieveService);
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(taskCustomFieldRetrieveService).retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_listing_workspace_fields_without_workspace_access() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> manager.retrieveCustomFieldsWorkspaceFieldsOnly(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldRetrieveService);
    }

    @Test
    void should_initialize_workspace_field_after_definition_access_and_settings_are_validated_and_initialize_activity() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        TaskCustomFieldDto fieldDto = field();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskCustomFieldVoConverter.map(request, WORKSPACE_ID, null)).thenReturn(vo);
        when(taskCustomFieldService.initializeFieldWithOptions(vo)).thenReturn(fieldDto);

        TaskCustomFieldResponse response = manager.initializeWorkspaceField(WORKSPACE_ID, request);

        assertThat(response.getTaskCustomFieldDto()).isSameAs(fieldDto);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldAccessValidator, taskCustomFieldVoConverter, taskCustomFieldDefinitionValidator, taskCustomFieldService, taskCustomFieldActivityService);
        inOrder.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, null);
        inOrder.verify(taskCustomFieldVoConverter).map(request, WORKSPACE_ID, null);
        inOrder.verify(taskCustomFieldDefinitionValidator).validateSettingsAndOptionsOfNewField(vo);
        inOrder.verify(taskCustomFieldService).initializeFieldWithOptions(vo);
        inOrder.verify(taskCustomFieldActivityService).initializeTaskCustomFieldInitializedActivity(ACCOUNT_ID, SESSION_ID, fieldDto);
    }

    @Test
    void should_throw_exception_when_initializing_workspace_field_without_definition_access() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, null);

        assertThatThrownBy(() -> manager.initializeWorkspaceField(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldService, taskCustomFieldVoConverter, taskCustomFieldActivityService);
    }

    @Test
    void should_not_save_workspace_field_when_settings_are_invalid() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        when(taskCustomFieldVoConverter.map(request, WORKSPACE_ID, null)).thenReturn(vo);
        doThrow(new BusinessException("task.custom-field.setting-not-for-type")).when(taskCustomFieldDefinitionValidator).validateSettingsAndOptionsOfNewField(vo);

        assertThatThrownBy(() -> manager.initializeWorkspaceField(WORKSPACE_ID, request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskCustomFieldService, taskCustomFieldActivityService);
    }

    @Test
    void should_initialize_project_own_field_in_workspace_of_project_and_initialize_activity() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        TaskCustomFieldDto fieldDto = field();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project());
        when(taskCustomFieldVoConverter.map(request, WORKSPACE_ID, PROJECT_ID)).thenReturn(vo);
        when(taskCustomFieldService.initializeFieldWithOptions(vo)).thenReturn(fieldDto);

        TaskCustomFieldResponse response = manager.initializeProjectOwnField(PROJECT_ID, request);

        assertThat(response.getTaskCustomFieldDto()).isSameAs(fieldDto);
        Mockito.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        Mockito.verify(taskCustomFieldDefinitionValidator).validateSettingsAndOptionsOfNewField(vo);
        Mockito.verify(taskCustomFieldActivityService).initializeTaskCustomFieldInitializedActivity(ACCOUNT_ID, SESSION_ID, fieldDto);
    }

    @Test
    void should_throw_exception_when_initializing_project_own_field_without_definition_access() {
        TaskCustomFieldInitializeRequest request = new TaskCustomFieldInitializeRequest();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project());
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> manager.initializeProjectOwnField(PROJECT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldService);
    }

    @Test
    void should_update_field_name_and_settings_and_initialize_activities() {
        TaskCustomFieldDto existing = field();
        TaskCustomFieldDto updated = field();
        TaskCustomFieldUpdateRequest request = new TaskCustomFieldUpdateRequest();
        TaskCustomFieldUpdateVo vo = new TaskCustomFieldUpdateVo();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskCustomFieldVoConverter.map(request, FIELD_ID)).thenReturn(vo);
        when(taskCustomFieldService.updateNameAndSettings(vo)).thenReturn(updated);

        TaskCustomFieldResponse response = manager.updateFieldNameAndSettings(FIELD_ID, request);

        assertThat(response.getTaskCustomFieldDto()).isSameAs(updated);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldAccessValidator, taskCustomFieldDefinitionValidator, taskCustomFieldService, taskCustomFieldActivityService);
        inOrder.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);
        inOrder.verify(taskCustomFieldDefinitionValidator).validateSettingsOfFieldUpdate(existing, vo);
        inOrder.verify(taskCustomFieldService).updateNameAndSettings(vo);
        inOrder.verify(taskCustomFieldActivityService).initializeTaskCustomFieldNameAndSettingsChangedActivities(ACCOUNT_ID, SESSION_ID, existing, updated);
    }

    @Test
    void should_throw_exception_when_updating_field_without_definition_access() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);

        assertThatThrownBy(() -> manager.updateFieldNameAndSettings(FIELD_ID, new TaskCustomFieldUpdateRequest()))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldService);
    }

    @Test
    void should_remove_field_and_its_values_with_performing_account_and_initialize_activity() {
        TaskCustomFieldDto existing = field();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);

        BaseResponse response = manager.removeFieldAndItsValues(FIELD_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskCustomFieldAccessValidator, taskCustomFieldService, taskCustomFieldActivityService);
        inOrder.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);
        inOrder.verify(taskCustomFieldService).removeFieldAndItsValues(FIELD_ID, ACCOUNT_ID);
        inOrder.verify(taskCustomFieldActivityService).initializeTaskCustomFieldRemovedActivity(ACCOUNT_ID, SESSION_ID, existing);
    }

    @Test
    void should_throw_exception_when_removing_field_without_definition_access() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);

        assertThatThrownBy(() -> manager.removeFieldAndItsValues(FIELD_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldService, taskCustomFieldActivityService);
    }

    @Test
    void should_reorder_workspace_fields_and_initialize_activity() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        request.setOrderedTaskCustomFieldIds(List.of("b", "a"));
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);

        BaseResponse response = manager.reorderWorkspaceFields(WORKSPACE_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskCustomFieldAccessValidator, taskCustomFieldService, taskCustomFieldActivityService);
        inOrder.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, null);
        inOrder.verify(taskCustomFieldService).reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, null, List.of("b", "a"));
        inOrder.verify(taskCustomFieldActivityService).initializeTaskCustomFieldOrderChangedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, null);
    }

    @Test
    void should_throw_exception_when_reordering_workspace_fields_without_definition_access() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, null);

        assertThatThrownBy(() -> manager.reorderWorkspaceFields(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldService);
    }

    @Test
    void should_reorder_project_own_fields_and_initialize_activity() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        request.setOrderedTaskCustomFieldIds(List.of("b", "a"));
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project());

        BaseResponse response = manager.reorderProjectOwnFields(PROJECT_ID, request);

        assertThat(response).isNotNull();
        Mockito.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        Mockito.verify(taskCustomFieldService).reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, PROJECT_ID, List.of("b", "a"));
        Mockito.verify(taskCustomFieldActivityService).initializeTaskCustomFieldOrderChangedActivity(ACCOUNT_ID, SESSION_ID, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_reordering_project_own_fields_without_definition_access() {
        TaskCustomFieldReorderRequest request = new TaskCustomFieldReorderRequest();
        when(projectRetrieveService.retrieveProject(PROJECT_ID)).thenReturn(project());
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> manager.reorderProjectOwnFields(PROJECT_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldService);
    }

    @Test
    void should_initialize_option_after_add_access_type_and_color_are_validated_and_initialize_activity() {
        TaskCustomFieldDto existing = field();
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        TaskCustomFieldOptionDto optionDto = option(FIELD_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(taskCustomFieldVoConverter.map(request)).thenReturn(vo);
        when(taskCustomFieldOptionService.initializeOption(FIELD_ID, vo)).thenReturn(optionDto);

        TaskCustomFieldOptionResponse response = manager.initializeOption(FIELD_ID, request);

        assertThat(response.getTaskCustomFieldOptionDto()).isSameAs(optionDto);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldAccessValidator, taskCustomFieldDefinitionValidator, taskCustomFieldOptionService, taskCustomFieldActivityService);
        inOrder.verify(taskCustomFieldAccessValidator).validateCanAddOption(ACCOUNT_ID, existing);
        inOrder.verify(taskCustomFieldDefinitionValidator).validateFieldTypeAcceptsOptions(existing);
        inOrder.verify(taskCustomFieldDefinitionValidator).validateOptionColor(vo);
        inOrder.verify(taskCustomFieldOptionService).initializeOption(FIELD_ID, vo);
        inOrder.verify(taskCustomFieldActivityService).initializeTaskCustomFieldOptionInitializedActivity(ACCOUNT_ID, SESSION_ID, existing, optionDto);
    }

    @Test
    void should_throw_exception_when_initializing_option_without_add_access() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanAddOption(ACCOUNT_ID, existing);

        assertThatThrownBy(() -> manager.initializeOption(FIELD_ID, new TaskCustomFieldOptionRequest()))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldOptionService, taskCustomFieldDefinitionValidator);
    }

    @Test
    void should_throw_exception_when_initializing_option_on_field_type_without_options() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        doThrow(new BusinessException("task.custom-field.setting-not-for-type")).when(taskCustomFieldDefinitionValidator).validateFieldTypeAcceptsOptions(existing);

        assertThatThrownBy(() -> manager.initializeOption(FIELD_ID, new TaskCustomFieldOptionRequest()))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskCustomFieldOptionService);
    }

    @Test
    void should_update_option_label_and_color_when_option_is_in_field_and_initialize_activities() {
        TaskCustomFieldDto existing = field();
        TaskCustomFieldOptionRequest request = new TaskCustomFieldOptionRequest();
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        TaskCustomFieldOptionDto optionDto = option(FIELD_ID);
        TaskCustomFieldOptionDto updatedOptionDto = option(FIELD_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(optionDto);
        when(taskCustomFieldVoConverter.map(request)).thenReturn(vo);
        when(taskCustomFieldOptionService.updateLabelAndColor(OPTION_ID, vo)).thenReturn(updatedOptionDto);

        TaskCustomFieldOptionResponse response = manager.updateOptionLabelAndColor(FIELD_ID, OPTION_ID, request);

        assertThat(response.getTaskCustomFieldOptionDto()).isSameAs(updatedOptionDto);
        Mockito.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);
        Mockito.verify(taskCustomFieldDefinitionValidator).validateOptionColor(vo);
        Mockito.verify(taskCustomFieldActivityService).initializeTaskCustomFieldOptionLabelAndColorChangedActivities(ACCOUNT_ID, SESSION_ID, existing, optionDto, updatedOptionDto);
    }

    @Test
    void should_throw_exception_when_updating_option_of_another_field() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(option("another-field"));

        assertThatThrownBy(() -> manager.updateOptionLabelAndColor(FIELD_ID, OPTION_ID, new TaskCustomFieldOptionRequest()))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldOptionService, taskCustomFieldActivityService);
    }

    @Test
    void should_throw_exception_when_updating_option_without_definition_access() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);

        assertThatThrownBy(() -> manager.updateOptionLabelAndColor(FIELD_ID, OPTION_ID, new TaskCustomFieldOptionRequest()))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldOptionService, taskCustomFieldOptionRetrieveService);
    }

    @Test
    void should_remove_option_keeping_task_values_when_option_is_in_field_and_initialize_activity() {
        TaskCustomFieldDto existing = field();
        TaskCustomFieldOptionDto optionDto = option(FIELD_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(optionDto);

        BaseResponse response = manager.removeOptionKeepingTaskValues(FIELD_ID, OPTION_ID);

        assertThat(response).isNotNull();
        Mockito.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);
        Mockito.verify(taskCustomFieldOptionService).removeOptionKeepingTaskValues(OPTION_ID, ACCOUNT_ID);
        Mockito.verify(taskCustomFieldActivityService).initializeTaskCustomFieldOptionRemovedActivity(ACCOUNT_ID, SESSION_ID, existing, optionDto);
    }

    @Test
    void should_throw_exception_when_removing_option_of_another_field() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(option("another-field"));

        assertThatThrownBy(() -> manager.removeOptionKeepingTaskValues(FIELD_ID, OPTION_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldOptionService, taskCustomFieldActivityService);
    }

    @Test
    void should_reorder_options_of_field_and_initialize_activity() {
        TaskCustomFieldDto existing = field();
        TaskCustomFieldOptionReorderRequest request = new TaskCustomFieldOptionReorderRequest();
        request.setOrderedTaskCustomFieldOptionIds(List.of("o2", "o1"));
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);

        BaseResponse response = manager.reorderOptionsOfField(FIELD_ID, request);

        assertThat(response).isNotNull();
        Mockito.verify(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);
        Mockito.verify(taskCustomFieldOptionService).reorderOptionsOfField(FIELD_ID, List.of("o2", "o1"));
        Mockito.verify(taskCustomFieldActivityService).initializeTaskCustomFieldOptionOrderChangedActivity(ACCOUNT_ID, SESSION_ID, existing);
    }

    @Test
    void should_throw_exception_when_reordering_options_without_definition_access() {
        TaskCustomFieldDto existing = field();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        doThrow(new NoAccessException()).when(taskCustomFieldAccessValidator).validateCanChangeFieldDefinition(ACCOUNT_ID, existing);

        assertThatThrownBy(() -> manager.reorderOptionsOfField(FIELD_ID, new TaskCustomFieldOptionReorderRequest()))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskCustomFieldOptionService);
    }

    private ProjectDto project() {
        ProjectDto projectDto = new ProjectDto();
        projectDto.setProjectId(PROJECT_ID);
        projectDto.setWorkspaceId(WORKSPACE_ID);
        return projectDto;
    }

    private TaskCustomFieldDto field() {
        TaskCustomFieldDto fieldDto = new TaskCustomFieldDto();
        fieldDto.setTaskCustomFieldId(FIELD_ID);
        fieldDto.setWorkspaceId(WORKSPACE_ID);
        return fieldDto;
    }

    private TaskCustomFieldOptionDto option(String fieldId) {
        TaskCustomFieldOptionDto optionDto = new TaskCustomFieldOptionDto();
        optionDto.setTaskCustomFieldOptionId(OPTION_ID);
        optionDto.setTaskCustomFieldId(fieldId);
        return optionDto;
    }
}
