package co.jinear.core.service.project.member;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

import static co.jinear.core.model.enumtype.workspace.WorkspaceActivityType.MEMBER_JOIN;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncProjectActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeProjectMemberAddedActivity() {

    }

    @Async
    public void initializeProjectMemberAddedBatchActivity(String initializedBy, List<ProjectMemberDto> projectMemberDtoList) {
        log.info("Initialize project member added batch activity started. initializedBy: {}", initializedBy);
        projectMemberDtoList.stream()
                .forEach(projectMemberDto ->
                        initializeActivity(initializedBy, projectMemberDto));
    }

    private void initializeActivity(String initializedBy, ProjectMemberDto projectMemberDto) {
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(projectMemberDto.getWorkspaceId())
                .projectId(projectMemberDto.getProjectId())
                .performedBy(initializedBy)
                .relatedObjectId(projectMemberDto.getAccountId())
                .type(MEMBER_JOIN)
                .build();
        workspaceActivityService.createWorkspaceActivity(vo);
    }


}
