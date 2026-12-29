package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.mockito.Mockito.when;

class ProjectMemberSyncServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private AsyncProjectActivityService asyncProjectActivityService;

    private ProjectMemberSyncService projectMemberSyncService;

    @BeforeEach
    void setUp() {
        projectMemberSyncService = new ProjectMemberSyncService(projectMemberService, asyncProjectActivityService);
    }

    @Test
    void should_add_workspace_members_except_initializer_and_record_join_activities() {
        List<ProjectMemberDto> addedMembers = List.of(new ProjectMemberDto(), new ProjectMemberDto());
        when(projectMemberService.addAllFromWorkspace(PROJECT_ID, List.of(ACCOUNT_ID))).thenReturn(addedMembers);

        projectMemberSyncService.syncProjectMembersWithWorkspace(PROJECT_ID, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(projectMemberService, asyncProjectActivityService);
        inOrder.verify(projectMemberService).addAllFromWorkspace(PROJECT_ID, List.of(ACCOUNT_ID));
        inOrder.verify(asyncProjectActivityService).initializeProjectMemberAddedBatchActivity(ACCOUNT_ID, addedMembers);
    }
}
