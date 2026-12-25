package co.jinear.core.service.project;

import co.jinear.core.model.entity.project.Project;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.project.member.ProjectMemberService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectDeleteService {

    private final ProjectRepository projectRepository;
    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectMemberService projectMemberService;
    private final PassiveService passiveService;

    @Transactional
    public String deleteProject(String projectId, String responsibleAccountId) {
        log.info("Delete project has started. projectId: {}, responsibleAccountId: {}", projectId, responsibleAccountId);
        Project project = projectRetrieveService.retrieveEntity(projectId);
        String passiveId = passiveService.createUserActionPassive(responsibleAccountId);
        project.setPassiveId(passiveId);
        projectRepository.save(project);
        projectMemberService.removeAllProjectMembersOfAProject(projectId, passiveId);
        log.info("Delete project has completed. projectId: {}, passiveId: {}", projectId, passiveId);
        return passiveId;
    }

    @Transactional
    public void deleteAllWorkspaceProjects(String workspaceId, String passiveId) {
        log.info("Delete all workspace projects has started. workspaceId: {}, passiveId: {}", workspaceId, passiveId);
        List<Project> projects = projectRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(workspaceId);
        projects.forEach(project -> project.setPassiveId(passiveId));
        projectRepository.saveAll(projects);
        projectMemberService.removeAllProjectMembershipsOfAWorkspace(workspaceId, passiveId);
        log.info("Delete all workspace projects has completed. workspaceId: {}, projectCount: {}", workspaceId, projects.size());
    }
}
