package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectDeleteServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectMemberService projectMemberService;
    @Mock
    private PassiveService passiveService;

    private ProjectDeleteService projectDeleteService;

    @BeforeEach
    void setUp() {
        projectDeleteService = new ProjectDeleteService(projectRepository, projectRetrieveService, projectMemberService, passiveService);
    }

    @Test
    void should_passivize_project_and_its_members_with_passive_of_responsible_account() {
        Project project = new Project();
        project.setProjectId(PROJECT_ID);
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        String passiveId = projectDeleteService.deleteProject(PROJECT_ID, ACCOUNT_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(project.getPassiveId()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(projectRepository, projectMemberService);
        inOrder.verify(projectRepository).save(project);
        inOrder.verify(projectMemberService).removeAllProjectMembersOfAProject(PROJECT_ID, PASSIVE_ID);
    }

    @Test
    void should_throw_exception_when_deleting_unknown_project() {
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> projectDeleteService.deleteProject(PROJECT_ID, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService, projectRepository, projectMemberService);
    }

    @Test
    void should_passivize_all_workspace_projects_and_memberships_with_given_passive() {
        Project firstProject = new Project();
        Project secondProject = new Project();
        List<Project> projects = List.of(firstProject, secondProject);
        when(projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(projects);

        projectDeleteService.deleteAllWorkspaceProjects(WORKSPACE_ID, PASSIVE_ID);

        assertThat(firstProject.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(secondProject.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(projectRepository).saveAll(projects);
        verify(projectMemberService).removeAllProjectMembershipsOfAWorkspace(WORKSPACE_ID, PASSIVE_ID);
        verifyNoInteractions(passiveService);
    }
}
