package co.jinear.core.task.customfield;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.validator.task.TaskCustomFieldAccessValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskCustomFieldAccessValidatorTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String CALLER = "caller";

    private final WorkspaceValidator workspaceValidator = Mockito.mock(WorkspaceValidator.class);
    private final TeamAccessValidator teamAccessValidator = Mockito.mock(TeamAccessValidator.class);
    private final TaskCustomFieldAccessValidator validator = new TaskCustomFieldAccessValidator(workspaceValidator, teamAccessValidator);

    private TaskCustomFieldDto field(String teamId, boolean membersCanAddOptions) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId("field-1");
        field.setWorkspaceId(WORKSPACE_ID);
        field.setTeamId(teamId);
        field.setMembersCanAddOptions(membersCanAddOptions);
        return field;
    }

    @Test
    void aWorkspaceFieldIsManagedByAWorkspaceOwnerOrAdmin() {
        validator.validateCanChangeFieldDefinition(CALLER, WORKSPACE_ID, null);

        Mockito.verify(workspaceValidator).validateHasAdminAccess(CALLER, WORKSPACE_ID);
        Mockito.verifyNoInteractions(teamAccessValidator);
    }

    @Test
    void aTeamFieldIsManagedByATeamAdminOrAWorkspaceOwnerOrAdmin() {
        validator.validateCanChangeFieldDefinition(CALLER, WORKSPACE_ID, TEAM_ID);

        Mockito.verify(teamAccessValidator).validateTeamAdminOrWorkspaceAdminOrWorkspaceOwner(CALLER, WORKSPACE_ID, TEAM_ID);
        Mockito.verify(workspaceValidator, Mockito.never()).validateHasAdminAccess(CALLER, WORKSPACE_ID);
    }

    @Test
    void aMemberCannotAddAnOptionToAFixedList() {
        TaskCustomFieldDto fixedList = field(TEAM_ID, false);

        assertThatThrownBy(() -> validator.validateCanAddOption(CALLER, fixedList)).isInstanceOf(NoAccessException.class);
    }

    @Test
    void aTeamMemberCanAddAnOptionToAnOpenTeamField() {
        TaskCustomFieldDto openList = field(TEAM_ID, true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, openList)).doesNotThrowAnyException();
        Mockito.verify(teamAccessValidator).validateTeamAccess(CALLER, WORKSPACE_ID, TEAM_ID);
    }

    @Test
    void aWorkspaceMemberCanAddAnOptionToAnOpenWorkspaceField() {
        TaskCustomFieldDto openList = field(null, true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, openList)).doesNotThrowAnyException();
        Mockito.verify(workspaceValidator).validateHasAccess(CALLER, WORKSPACE_ID);
    }

    @Test
    void aTeamAdminCanAddAnOptionToAFixedList() {
        TaskCustomFieldDto fixedList = field(TEAM_ID, false);
        Mockito.when(teamAccessValidator.checkTeamAdminAccess(CALLER, WORKSPACE_ID, TEAM_ID)).thenReturn(true);

        assertThatCode(() -> validator.validateCanAddOption(CALLER, fixedList)).doesNotThrowAnyException();
    }
}
