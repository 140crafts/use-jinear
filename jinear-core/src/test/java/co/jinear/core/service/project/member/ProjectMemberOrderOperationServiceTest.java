package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.repository.ProjectMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ProjectMemberOrderOperationServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String PROJECT_MEMBER_ID = "project-member-1";
    private static final int CURRENT_ORDER = 3;
    private static final int LAST_ORDER = 6;

    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private ProjectMemberOrderOperationService projectMemberOrderOperationService;

    @BeforeEach
    void setUp() {
        projectMemberOrderOperationService = new ProjectMemberOrderOperationService(projectMemberRepository, projectMemberRetrieveService);
        ProjectMember projectMember = new ProjectMember();
        projectMember.setProjectMemberId(PROJECT_MEMBER_ID);
        projectMember.setWorkspaceId(WORKSPACE_ID);
        projectMember.setOrder(CURRENT_ORDER);
        when(projectMemberRetrieveService.retrieveEntity(ACCOUNT_ID, PROJECT_ID)).thenReturn(projectMember);
        when(projectMemberRetrieveService.retrieveLastOrder(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(LAST_ORDER);
    }

    @Test
    void should_shift_memberships_between_when_project_moves_down() {
        projectMemberOrderOperationService.changeOrder(ACCOUNT_ID, PROJECT_ID, LAST_ORDER);

        verify(projectMemberRepository).updateOrderDownward(ACCOUNT_ID, WORKSPACE_ID, CURRENT_ORDER, LAST_ORDER);
        verify(projectMemberRepository).updateOrder(PROJECT_MEMBER_ID, LAST_ORDER);
        verifyNoMoreInteractions(projectMemberRepository);
    }

    @Test
    void should_shift_memberships_between_when_project_moves_up() {
        projectMemberOrderOperationService.changeOrder(ACCOUNT_ID, PROJECT_ID, 0);

        verify(projectMemberRepository).updateOrderUpward(ACCOUNT_ID, WORKSPACE_ID, CURRENT_ORDER, 0);
        verify(projectMemberRepository).updateOrder(PROJECT_MEMBER_ID, 0);
        verifyNoMoreInteractions(projectMemberRepository);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, LAST_ORDER + 1})
    void should_throw_exception_when_new_order_is_out_of_range(int newOrder) {
        assertThatThrownBy(() -> projectMemberOrderOperationService.changeOrder(ACCOUNT_ID, PROJECT_ID, newOrder))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRepository);
    }
}
