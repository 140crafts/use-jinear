package co.jinear.core.service.project.member;

import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.repository.ProjectMemberRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectMemberListingService {

    private final int PAGE_SIZE = 500;
    private static final int MEMBERS_OF_PROJECTS_PAGE_SIZE = 100;

    private final ProjectMemberRepository projectMemberRepository;
    private final AccountRetrieveService accountRetrieveService;
    private final MediaRetrieveService mediaRetrieveService;
    private final ProjectMemberConverter projectMemberConverter;

    public Page<ProjectMemberDto> retrieveProjectMembers(String projectId, int page) {
        log.info("Retrieve project members has started. projectId: {}, page: {}", projectId, page);
        return projectMemberRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateAsc(projectId, PageRequest.of(page, PAGE_SIZE))
                .map(projectMemberConverter::map)
                .map(this::fillAccountDtoIfPresent);
    }

    public Page<ProjectMemberDto> retrieveMembersOfProjectsInProjectAndUsernameOrder(String workspaceId, List<String> projectIds, int page) {
        log.info("Retrieve members of projects in project and username order has started. workspaceId: {}, projectIds: {}, page: {}", workspaceId, projectIds, page);
        PageRequest pageRequest = PageRequest.of(page, MEMBERS_OF_PROJECTS_PAGE_SIZE);
        if (projectIds.isEmpty()) {
            return Page.empty(pageRequest);
        }
        return projectMemberRepository.findAllInProjectsOfWorkspaceOrderedByProjectAndUsername(workspaceId, projectIds, pageRequest)
                .map(projectMemberConverter::map);
    }

    private ProjectMemberDto fillAccountDtoIfPresent(ProjectMemberDto projectMemberDto) {
        log.info("Fill accountDto if present has started for projectMemberDto: {}", projectMemberDto);
        accountRetrieveService.retrieveOptional(projectMemberDto.getAccountId())
                .map(this::fillProfilePictureIfPresent)
                .ifPresent(projectMemberDto::setAccount);
        return projectMemberDto;
    }

    private AccountDto fillProfilePictureIfPresent(AccountDto accountDto) {
        log.info("Fill accountDto profile picture if present has started for accountDto: {}", accountDto);
        mediaRetrieveService.retrieveProfilePictureOptional(accountDto.getAccountId()).ifPresent(accountDto::setProfilePicture);
        return accountDto;
    }
}
