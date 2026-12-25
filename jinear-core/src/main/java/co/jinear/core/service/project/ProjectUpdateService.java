package co.jinear.core.service.project;

import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.validator.project.ProjectValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectUpdateService {

    private final ProjectRetrieveService projectRetrieveService;
    private final ProjectRepository projectRepository;
    private final TaskFtsRefreshService taskFtsRefreshService;
    private final ProjectValidator projectValidator;

    public void updateProjectTaskVisibilityType(String teamId, ProjectTaskVisibilityType taskVisibilityType) {
        log.info("Update project task visibility type has started. teamId: {}, taskVisibilityType: {}", teamId, taskVisibilityType);
        Project project = projectRetrieveService.retrieveEntity(teamId);
        project.setTaskVisibility(taskVisibilityType);
        projectRepository.save(project);
        taskFtsRefreshService.markDirty();
    }

    public void updateProjectName(String teamId, String name) {
        log.info("Update project name has started. teamId: {}, name: {}", teamId, name);
        Project project = projectRetrieveService.retrieveEntity(teamId);
        if (project.getName().equals(name)) {
            return;
        }
        projectValidator.validateProjectNameIsNotUsedInWorkspace(name, project.getWorkspaceId());
        project.setName(name);
        projectRepository.save(project);
        taskFtsRefreshService.markDirty();
    }

    public void updateProjectState(String teamId, ProjectStateType teamState) {
        log.info("Update project state has started. teamId: {}, teamState: {}", teamId, teamState);
        Project project = projectRetrieveService.retrieveEntity(teamId);
        project.setTeamState(teamState);
        projectRepository.save(project);
    }
}
