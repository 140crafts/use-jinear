package co.jinear.core.service.project.member;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeProjectMemberAddedActivity(String performedBy, String performedBySessionId, ProjectMemberDto projectMemberDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectMemberDto);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_ADDED);
        retrieveRoleName(projectMemberDto).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectMemberJoinedActivity(String performedBy, String performedBySessionId, ProjectMemberDto projectMemberDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectMemberDto);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_JOINED);
        retrieveRoleName(projectMemberDto).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectMemberLeftActivity(String performedBy, String performedBySessionId, ProjectMemberDto projectMemberDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectMemberDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_LEFT);
        retrieveRoleName(projectMemberDtoBeforeRemove).ifPresent(vo::setOldState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectMemberRemovedActivity(String performedBy, String performedBySessionId, ProjectMemberDto projectMemberDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, projectMemberDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_REMOVED);
        retrieveRoleName(projectMemberDtoBeforeRemove).ifPresent(vo::setOldState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private Optional<String> retrieveRoleName(ProjectMemberDto projectMemberDto) {
        return Optional.of(projectMemberDto).map(ProjectMemberDto::getRole).map(ProjectMemberRoleType::name);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, ProjectMemberDto projectMemberDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(projectMemberDto.getWorkspaceId())
                .projectId(projectMemberDto.getProjectId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(projectMemberDto.getAccountId())
                .build();
    }
}
