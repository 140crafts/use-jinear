package co.jinear.core.service.project.member;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMemberConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.repository.ProjectMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectMemberRetrieveServiceTest extends BaseTest {

    private static final String PROJECT_MEMBER_ID = "project-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final List<String> ACCOUNT_IDS = List.of("account-1", "account-2");
    private static final List<String> PROJECT_IDS = List.of("project-1", "project-2");

    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private ProjectMemberConverter projectMemberConverter;

    private ProjectMemberRetrieveService projectMemberRetrieveService;

    @BeforeEach
    void setUp() {
        projectMemberRetrieveService = new ProjectMemberRetrieveService(projectMemberRepository, projectMemberConverter);
    }

    @Test
    void should_retrieve_project_member_entity() {
        ProjectMember projectMember = new ProjectMember();
        when(projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull(PROJECT_MEMBER_ID)).thenReturn(Optional.of(projectMember));

        ProjectMember result = projectMemberRetrieveService.retrieveEntity(PROJECT_MEMBER_ID);

        assertThat(result).isSameAs(projectMember);
    }

    @Test
    void should_throw_exception_when_project_member_entity_is_not_found() {
        when(projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull(PROJECT_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberRetrieveService.retrieveEntity(PROJECT_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_project_member_by_id() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull(PROJECT_MEMBER_ID)).thenReturn(Optional.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        ProjectMemberDto result = projectMemberRetrieveService.retrieve(PROJECT_MEMBER_ID);

        assertThat(result).isSameAs(projectMemberDto);
    }

    @Test
    void should_throw_exception_when_project_member_id_is_not_found() {
        when(projectMemberRepository.findByProjectMemberIdAndPassiveIdIsNull(PROJECT_MEMBER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberRetrieveService.retrieve(PROJECT_MEMBER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_project_member_by_account_and_project() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID)).thenReturn(Optional.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        ProjectMemberDto result = projectMemberRetrieveService.retrieve(ACCOUNT_ID, PROJECT_ID);

        assertThat(result).isSameAs(projectMemberDto);
    }

    @Test
    void should_throw_exception_when_account_is_not_in_project() {
        when(projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberRetrieveService.retrieve(ACCOUNT_ID, PROJECT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_account_is_not_in_project() {
        when(projectMemberRepository.findByAccountIdAndProjectIdAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID)).thenReturn(Optional.empty());

        Optional<ProjectMemberDto> result = projectMemberRetrieveService.retrieveOptional(ACCOUNT_ID, PROJECT_ID);

        assertThat(result).isEmpty();
        verifyNoInteractions(projectMemberConverter);
    }

    @Test
    void should_list_all_memberships_of_account_in_active_projects() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findAllByAccountIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        List<ProjectMemberDto> result = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID);

        assertThat(result).containsExactly(projectMemberDto);
    }

    @Test
    void should_list_memberships_of_account_in_workspace() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        List<ProjectMemberDto> result = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(projectMemberDto);
    }

    @Test
    void should_list_project_ids_of_account_in_workspace_without_conversion() {
        ProjectMember firstMembership = new ProjectMember();
        firstMembership.setProjectId("project-1");
        ProjectMember secondMembership = new ProjectMember();
        secondMembership.setProjectId("project-2");
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(List.of(firstMembership, secondMembership));

        List<String> result = projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly("project-1", "project-2");
        verifyNoInteractions(projectMemberConverter);
    }

    @Test
    void should_list_memberships_of_account_in_active_projects_of_workspace() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullAndProject_ProjectStateOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID, ProjectStateType.ACTIVE)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        List<ProjectMemberDto> result = projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(projectMemberDto);
    }

    @Test
    void should_list_project_ids_of_account_in_active_projects_of_workspace_without_conversion() {
        ProjectMember firstMembership = new ProjectMember();
        firstMembership.setProjectId("project-1");
        ProjectMember secondMembership = new ProjectMember();
        secondMembership.setProjectId("project-2");
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullAndProject_ProjectStateOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID, ProjectStateType.ACTIVE)).thenReturn(List.of(firstMembership, secondMembership));

        List<String> result = projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly("project-1", "project-2");
        verifyNoInteractions(projectMemberConverter);
    }

    @Test
    void should_report_project_member_when_membership_count_is_positive() {
        when(projectMemberRepository.countAllByAccountIdAndProjectIdAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID)).thenReturn(1L);

        boolean member = projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID);

        assertThat(member).isTrue();
    }

    @Test
    void should_report_not_project_member_when_membership_count_is_zero() {
        when(projectMemberRepository.countAllByAccountIdAndProjectIdAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID)).thenReturn(0L);

        boolean member = projectMemberRetrieveService.isAccountProjectMember(ACCOUNT_ID, PROJECT_ID);

        assertThat(member).isFalse();
    }

    @Test
    void should_confirm_all_accounts_are_project_members_when_counts_match() {
        when(projectMemberRepository.countAllByAccountIdIsInAndProjectIdAndPassiveIdIsNull(ACCOUNT_IDS, PROJECT_ID)).thenReturn(2L);

        boolean allMembers = projectMemberRetrieveService.isAllProjectMember(ACCOUNT_IDS, PROJECT_ID);

        assertThat(allMembers).isTrue();
    }

    @Test
    void should_refuse_when_any_account_is_not_project_member() {
        when(projectMemberRepository.countAllByAccountIdIsInAndProjectIdAndPassiveIdIsNull(ACCOUNT_IDS, PROJECT_ID)).thenReturn(1L);

        boolean allMembers = projectMemberRetrieveService.isAllProjectMember(ACCOUNT_IDS, PROJECT_ID);

        assertThat(allMembers).isFalse();
    }

    @Test
    void should_report_role_in_project_when_role_count_is_positive() {
        when(projectMemberRepository.countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(1L);

        boolean hasRole = projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN);

        assertThat(hasRole).isTrue();
    }

    @Test
    void should_report_no_role_in_project_when_role_count_is_zero() {
        when(projectMemberRepository.countAllByAccountIdAndProjectIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN)).thenReturn(0L);

        boolean hasRole = projectMemberRetrieveService.isAccountHasRoleInProject(ACCOUNT_ID, PROJECT_ID, ProjectMemberRoleType.ADMIN);

        assertThat(hasRole).isFalse();
    }

    @Test
    void should_order_memberships_by_star_then_order_and_put_memberships_without_order_last() {
        ProjectMember withoutOrder = buildMembership(false, null);
        ProjectMember second = buildMembership(false, 2);
        ProjectMember first = buildMembership(false, 1);
        ProjectMember starredWithoutOrder = buildMembership(true, null);
        ProjectMember starred = buildMembership(true, 3);
        when(projectMemberRepository.findAllByAccountIdAndWorkspaceIdAndPassiveIdIsNullAndProject_PassiveIdIsNullOrderByCreatedDateAsc(ACCOUNT_ID, WORKSPACE_ID))
                .thenReturn(List.of(withoutOrder, second, first, starredWithoutOrder, starred));

        List<ProjectMember> result = projectMemberRetrieveService.retrieveEntitiesInOrderOfAccount(ACCOUNT_ID, WORKSPACE_ID);

        assertThat(result).containsExactly(starred, starredWithoutOrder, first, second, withoutOrder);
    }

    private ProjectMember buildMembership(boolean isStarred, Integer order) {
        ProjectMember projectMember = new ProjectMember();
        projectMember.setIsStarred(isStarred);
        projectMember.setOrder(order);
        return projectMember;
    }

    @Test
    void should_list_memberships_of_account_in_given_projects() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findAllByWorkspaceIdAndAccountIdAndProjectIdInAndPassiveIdIsNull(WORKSPACE_ID, ACCOUNT_ID, PROJECT_IDS)).thenReturn(List.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        List<ProjectMemberDto> result = projectMemberRetrieveService.retrieveMemberships(WORKSPACE_ID, ACCOUNT_ID, PROJECT_IDS);

        assertThat(result).containsExactly(projectMemberDto);
    }

    @Test
    void should_retrieve_membership_in_project_of_workspace() {
        ProjectMember projectMember = new ProjectMember();
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        when(projectMemberRepository.findByAccountIdAndWorkspaceIdAndProjectIdAndPassiveIdIsNull(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID)).thenReturn(Optional.of(projectMember));
        when(projectMemberConverter.map(projectMember)).thenReturn(projectMemberDto);

        Optional<ProjectMemberDto> result = projectMemberRetrieveService.retrieveMembership(WORKSPACE_ID, PROJECT_ID, ACCOUNT_ID);

        assertThat(result).containsSame(projectMemberDto);
    }
}
