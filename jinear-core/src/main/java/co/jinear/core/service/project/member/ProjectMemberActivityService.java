package co.jinear.core.service.project.member;

import co.jinear.core.model.dto.team.member.TeamMemberDto;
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

    public void initializeProjectMemberAddedActivity(String performedBy, String performedBySessionId, TeamMemberDto teamMemberDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamMemberDto);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_ADDED);
        retrieveRoleName(teamMemberDto).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectMemberJoinedActivity(String performedBy, String performedBySessionId, TeamMemberDto teamMemberDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamMemberDto);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_JOINED);
        retrieveRoleName(teamMemberDto).ifPresent(vo::setNewState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectMemberLeftActivity(String performedBy, String performedBySessionId, TeamMemberDto teamMemberDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamMemberDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_LEFT);
        retrieveRoleName(teamMemberDtoBeforeRemove).ifPresent(vo::setOldState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeProjectMemberRemovedActivity(String performedBy, String performedBySessionId, TeamMemberDto teamMemberDtoBeforeRemove) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, teamMemberDtoBeforeRemove);
        vo.setType(WorkspaceActivityType.PROJECT_MEMBER_REMOVED);
        retrieveRoleName(teamMemberDtoBeforeRemove).ifPresent(vo::setOldState);
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private Optional<String> retrieveRoleName(TeamMemberDto teamMemberDto) {
        return Optional.of(teamMemberDto).map(TeamMemberDto::getRole).map(ProjectMemberRoleType::name);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, TeamMemberDto teamMemberDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(teamMemberDto.getWorkspaceId())
                .teamId(teamMemberDto.getTeamId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(teamMemberDto.getAccountId())
                .build();
    }
}
