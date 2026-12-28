package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class TaskCustomFieldAccessValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String CALLER = "caller";

    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;

    private TaskCustomFieldAccessValidator validator;

    @BeforeEach
    void setUp() {
        validator = new TaskCustomFieldAccessValidator(workspaceValidator, projectAccessValidator);
    }

    @Test
    void should_require_workspace_admin_to_change_definition_of_workspace_field() {
        validator.validateCanChangeFieldDefinition(CALLER, WORKSPACE_ID, null);

        Mockito.verify(workspaceValidator).validateHasAdminAccess(CALLER, WORKSPACE_ID);
        Mockito.verifyNoInteractions(projectAccessValidator);
    }

    @Test
    void should_require_project_admin_or_workspace_admin_to_change_definition_of_project_field() {
        validator.validateCanChangeFieldDefinition(CALLER, WORKSPACE_ID, PROJECT_ID);

        Mockito.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, PROJECT_ID);
        Mockito.verify(workspaceValidator, Mockito.never()).validateHasAdminAccess(CALLER, WORKSPACE_ID);
    }

    @Test
    void should_use_scope_of_field_when_changing_definition_with_field_dto() {
        TaskCustomFieldDto projectField = field(PROJECT_ID, false);

        validator.validateCanChangeFieldDefinition(CALLER, projectField);

        Mockito.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_account_cannot_change_definition_of_workspace_field() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(CALLER, WORKSPACE_ID);

        assertThatThrownBy(() -> validator.validateCanChangeFieldDefinition(CALLER, WORKSPACE_ID, null))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_require_workspace_access_to_read_workspace_field() {
        TaskCustomFieldDto workspaceField = field(null, false);

        validator.validateCanReadField(CALLER, workspaceField);

        Mockito.verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
        Mockito.verifyNoInteractions(projectAccessValidator);
    }

    @Test
    void should_require_project_access_to_read_project_field() {
        TaskCustomFieldDto projectField = field(PROJECT_ID, false);

        validator.validateCanReadField(CALLER, projectField);

        Mockito.verify(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, PROJECT_ID);
        Mockito.verifyNoInteractions(workspaceValidator);
    }

    @Test
    void should_throw_exception_when_member_adds_option_to_fixed_list() {
        TaskCustomFieldDto fixedList = field(PROJECT_ID, false);

        assertThatThrownBy(() -> validator.validateCanAddOption(CALLER, fixedList)).isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_accept_project_member_adding_option_to_open_project_field() {
        TaskCustomFieldDto openList = field(PROJECT_ID, true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, openList)).doesNotThrowAnyException();
        Mockito.verify(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_accept_workspace_member_adding_option_to_open_workspace_field() {
        TaskCustomFieldDto openList = field(null, true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, openList)).doesNotThrowAnyException();
        Mockito.verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
    }

    @Test
    void should_accept_project_admin_adding_option_to_fixed_list() {
        TaskCustomFieldDto fixedList = field(PROJECT_ID, false);
        when(projectAccessValidator.checkProjectAdminAccess(CALLER, WORKSPACE_ID, PROJECT_ID)).thenReturn(true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, fixedList)).doesNotThrowAnyException();
    }

    @Test
    void should_accept_workspace_admin_adding_option_to_fixed_workspace_list() {
        TaskCustomFieldDto fixedList = field(null, false);
        when(workspaceValidator.isWorkspaceAdminOrOwner(CALLER, WORKSPACE_ID)).thenReturn(true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, fixedList)).doesNotThrowAnyException();
    }

    @Test
    void should_throw_exception_when_outsider_adds_option_to_open_project_field() {
        TaskCustomFieldDto openList = field(PROJECT_ID, true);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(CALLER, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> validator.validateCanAddOption(CALLER, openList)).isInstanceOf(NoAccessException.class);
    }

    private TaskCustomFieldDto field(String projectId, boolean membersCanAddOptions) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId("field-1");
        field.setWorkspaceId(WORKSPACE_ID);
        field.setProjectId(projectId);
        field.setMembersCanAddOptions(membersCanAddOptions);
        return field;
    }
}
