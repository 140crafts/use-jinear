package co.jinear.core.service.workspace.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceMemberDtoConverter;
import co.jinear.core.converter.workspace.WorkspaceMemberDtoDetailedConverter;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.workspace.DetailedWorkspaceMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceMember;
import co.jinear.core.repository.WorkspaceMemberRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceMemberListingServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final PageRequest PAGE_REQUEST = PageRequest.of(0, 250);

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private WorkspaceMemberDtoConverter workspaceMemberDtoConverter;
    @Mock
    private WorkspaceMemberDtoDetailedConverter workspaceMemberDtoDetailedConverter;

    private WorkspaceMemberListingService workspaceMemberListingService;

    @BeforeEach
    void setUp() {
        workspaceMemberListingService = new WorkspaceMemberListingService(
                workspaceMemberRepository,
                accountRetrieveService,
                mediaRetrieveService,
                workspaceMemberDtoConverter,
                workspaceMemberDtoDetailedConverter
        );
    }

    @Test
    void should_list_workspace_memberships_of_account_in_detail() {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        DetailedWorkspaceMemberDto detailedWorkspaceMemberDto = new DetailedWorkspaceMemberDto();
        when(workspaceMemberRepository.findAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(List.of(workspaceMember));
        when(workspaceMemberDtoDetailedConverter.mapToDetailed(workspaceMember)).thenReturn(detailedWorkspaceMemberDto);

        List<DetailedWorkspaceMemberDto> result = workspaceMemberListingService.retrieveAccountsWorkspaceMemberships(ACCOUNT_ID);

        assertThat(result).containsExactly(detailedWorkspaceMemberDto);
    }

    @Test
    void should_list_workspace_members_without_account_lookup() {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        WorkspaceMemberDto workspaceMemberDto = buildMemberDto();
        Page<WorkspaceMember> memberPage = new PageImpl<>(List.of(workspaceMember));
        when(workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, PAGE_REQUEST)).thenReturn(memberPage);
        when(workspaceMemberDtoConverter.map(workspaceMember)).thenReturn(workspaceMemberDto);

        Page<WorkspaceMemberDto> result = workspaceMemberListingService.retrieveWorkspaceMembers(WORKSPACE_ID, PAGE_REQUEST);

        assertThat(result.getContent()).containsExactly(workspaceMemberDto);
        verifyNoInteractions(accountRetrieveService, mediaRetrieveService);
    }

    @Test
    void should_list_all_workspace_members() {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        WorkspaceMemberDto workspaceMemberDto = buildMemberDto();
        when(workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID)).thenReturn(List.of(workspaceMember));
        when(workspaceMemberDtoConverter.map(workspaceMember)).thenReturn(workspaceMemberDto);

        List<WorkspaceMemberDto> result = workspaceMemberListingService.listAllWorkspaceMembers(WORKSPACE_ID);

        assertThat(result).containsExactly(workspaceMemberDto);
    }

    @Test
    void should_fill_account_and_profile_picture_in_detailed_listing() {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        WorkspaceMemberDto workspaceMemberDto = buildMemberDto();
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        Page<WorkspaceMember> memberPage = new PageImpl<>(List.of(workspaceMember));
        when(workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, PAGE_REQUEST)).thenReturn(memberPage);
        when(workspaceMemberDtoConverter.map(workspaceMember)).thenReturn(workspaceMemberDto);
        when(accountRetrieveService.retrieveOptional(ACCOUNT_ID)).thenReturn(Optional.of(accountDto));
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.of(profilePicture));

        Page<WorkspaceMemberDto> result = workspaceMemberListingService.retrieveWorkspaceMembersDetailed(WORKSPACE_ID, PAGE_REQUEST);

        WorkspaceMemberDto detailedMember = result.getContent().getFirst();
        assertThat(detailedMember.getAccount()).isSameAs(accountDto);
        assertThat(detailedMember.getAccount().getProfilePicture()).isSameAs(profilePicture);
    }

    @Test
    void should_leave_account_empty_in_detailed_listing_when_account_is_not_found() {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        WorkspaceMemberDto workspaceMemberDto = buildMemberDto();
        Page<WorkspaceMember> memberPage = new PageImpl<>(List.of(workspaceMember));
        when(workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, PAGE_REQUEST)).thenReturn(memberPage);
        when(workspaceMemberDtoConverter.map(workspaceMember)).thenReturn(workspaceMemberDto);
        when(accountRetrieveService.retrieveOptional(ACCOUNT_ID)).thenReturn(Optional.empty());

        Page<WorkspaceMemberDto> result = workspaceMemberListingService.retrieveWorkspaceMembersDetailed(WORKSPACE_ID, PAGE_REQUEST);

        assertThat(result.getContent().getFirst().getAccount()).isNull();
        verifyNoInteractions(mediaRetrieveService);
    }

    @Test
    void should_keep_account_without_profile_picture_in_detailed_listing() {
        WorkspaceMember workspaceMember = new WorkspaceMember();
        WorkspaceMemberDto workspaceMemberDto = buildMemberDto();
        AccountDto accountDto = new AccountDto();
        accountDto.setAccountId(ACCOUNT_ID);
        Page<WorkspaceMember> memberPage = new PageImpl<>(List.of(workspaceMember));
        when(workspaceMemberRepository.findAllByWorkspaceIdAndPassiveIdIsNullOrderByCreatedDateAsc(WORKSPACE_ID, PAGE_REQUEST)).thenReturn(memberPage);
        when(workspaceMemberDtoConverter.map(workspaceMember)).thenReturn(workspaceMemberDto);
        when(accountRetrieveService.retrieveOptional(ACCOUNT_ID)).thenReturn(Optional.of(accountDto));
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.empty());

        Page<WorkspaceMemberDto> result = workspaceMemberListingService.retrieveWorkspaceMembersDetailed(WORKSPACE_ID, PAGE_REQUEST);

        assertThat(result.getContent().getFirst().getAccount()).isSameAs(accountDto);
        assertThat(accountDto.getProfilePicture()).isNull();
    }

    @Test
    void should_count_active_workspace_members() {
        when(workspaceMemberRepository.countAllByWorkspaceIdAndPassiveIdIsNull(WORKSPACE_ID)).thenReturn(2L);

        Long count = workspaceMemberListingService.workspaceActiveMemberCount(WORKSPACE_ID);

        assertThat(count).isEqualTo(2L);
    }

    private WorkspaceMemberDto buildMemberDto() {
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        workspaceMemberDto.setAccountId(ACCOUNT_ID);
        workspaceMemberDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceMemberDto;
    }
}
