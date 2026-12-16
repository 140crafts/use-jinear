package co.jinear.core.validator.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.service.note.notebook.NotebookMemberRetrieveService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotebookAccessValidatorTest extends BaseTest {

    private static final String NOTEBOOK_OWNER_ID = "notebook-owner";
    private static final String VIEWER_ID = "viewer";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";

    @Mock
    private NotebookMemberRetrieveService notebookMemberRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;

    private NotebookAccessValidator notebookAccessValidator;

    @BeforeEach
    void setUp() {
        notebookAccessValidator = new NotebookAccessValidator(
                notebookMemberRetrieveService,
                workspaceValidator
        );
    }

    @Test
    void should_give_access_to_notebook_owner_without_further_checks() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PRIVATE);

        boolean hasAccess = notebookAccessValidator.hasAccess(NOTEBOOK_OWNER_ID, notebookDto);

        assertThat(hasAccess).isTrue();
        verifyNoInteractions(notebookMemberRetrieveService, workspaceValidator);
    }

    @Test
    void should_refuse_private_notebook_of_someone_else() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PRIVATE);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(false);

        boolean hasAccess = notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto);

        assertThat(hasAccess).isFalse();
        verifyNoInteractions(notebookMemberRetrieveService);
    }

    @Test
    void should_give_access_to_shared_notebook_for_its_members() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(notebookMemberRetrieveService.isNotebookMember(VIEWER_ID, NOTEBOOK_ID)).thenReturn(true);

        boolean hasAccess = notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto);

        assertThat(hasAccess).isTrue();
    }

    @Test
    void should_refuse_shared_notebook_for_a_non_member() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(notebookMemberRetrieveService.isNotebookMember(VIEWER_ID, NOTEBOOK_ID)).thenReturn(false);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(false);

        boolean hasAccess = notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto);

        assertThat(hasAccess).isFalse();
    }

    @Test
    void should_give_access_to_workspace_public_notebook_for_workspace_members() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
        when(workspaceValidator.isAccountWorkspaceMember(VIEWER_ID, WORKSPACE_ID)).thenReturn(true);

        boolean hasAccess = notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto);

        assertThat(hasAccess).isTrue();
        verifyNoInteractions(notebookMemberRetrieveService);
    }

    @Test
    void should_refuse_workspace_public_notebook_for_an_account_outside_the_workspace() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
        when(workspaceValidator.isAccountWorkspaceMember(VIEWER_ID, WORKSPACE_ID)).thenReturn(false);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(false);

        boolean hasAccess = notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto);

        assertThat(hasAccess).isFalse();
    }

    @Test
    void should_give_access_to_every_notebook_for_workspace_admin() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PRIVATE);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(true);

        boolean hasAccess = notebookAccessValidator.hasAccess(VIEWER_ID, notebookDto);

        assertThat(hasAccess).isTrue();
    }

    @Test
    void should_pass_access_validation_when_account_has_access() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PRIVATE);

        notebookAccessValidator.validateHasAccess(NOTEBOOK_OWNER_ID, notebookDto);
    }

    @Test
    void should_throw_exception_when_account_has_no_access() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.PRIVATE);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> notebookAccessValidator.validateHasAccess(VIEWER_ID, notebookDto))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_pass_manage_access_validation_for_notebook_owner() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);

        notebookAccessValidator.validateHasManageAccess(NOTEBOOK_OWNER_ID, notebookDto);

        verifyNoInteractions(workspaceValidator);
    }

    @Test
    void should_pass_manage_access_validation_for_workspace_admin() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(true);

        notebookAccessValidator.validateHasManageAccess(VIEWER_ID, notebookDto);
    }

    @Test
    void should_throw_exception_when_notebook_member_tries_to_manage_shared_notebook() {
        NotebookDto notebookDto = buildNotebook(NotebookVisibilityType.SHARED);
        when(workspaceValidator.isWorkspaceAdminOrOwner(VIEWER_ID, WORKSPACE_ID)).thenReturn(false);

        assertThatThrownBy(() -> notebookAccessValidator.validateHasManageAccess(VIEWER_ID, notebookDto))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(notebookMemberRetrieveService);
    }

    private NotebookDto buildNotebook(NotebookVisibilityType visibility) {
        NotebookDto notebookDto = new NotebookDto();
        notebookDto.setNotebookId(NOTEBOOK_ID);
        notebookDto.setWorkspaceId(WORKSPACE_ID);
        notebookDto.setOwnerId(NOTEBOOK_OWNER_ID);
        notebookDto.setVisibility(visibility);
        return notebookDto;
    }
}
