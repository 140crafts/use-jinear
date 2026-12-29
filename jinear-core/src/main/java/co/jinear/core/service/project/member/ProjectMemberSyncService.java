package co.jinear.core.service.project.member;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberSyncService {

    private final ProjectMemberService projectMemberService;
    private final AsyncProjectActivityService asyncProjectActivityService;

    public void syncProjectMembersWithWorkspace(String projectId, String initializedBy) {
        log.info("Sync members with workspace has started.");
        List<ProjectMemberDto> projectMemberDtoList = projectMemberService.addAllFromWorkspace(projectId, List.of(initializedBy));
        asyncProjectActivityService.initializeProjectMemberAddedBatchActivity(initializedBy, projectMemberDtoList);
    }
}
