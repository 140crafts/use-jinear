package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.CurrentAccountProjectMembershipDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.project.AddProjectMemberRequest;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ProjectMemberConverterTest extends BaseTest {

    private static final String PROJECT_MEMBER_ID = "project-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String EMAIL = "member@jinear.test";
    private static final String USERNAME = "member";

    @Mock
    private ProjectDtoConverter projectDtoConverter;

    private ProjectMemberConverter converter;

    @BeforeEach
    void setUp() {
        converter = new ProjectMemberConverterImpl(projectDtoConverter);
    }

    @Test
    void should_map_project_member_to_dto_with_account_username_and_project() {
        Date createdDate = new Date(1_000L);
        Username username = new Username();
        username.setUsername(USERNAME);
        Account account = new Account();
        account.setAccountId(ACCOUNT_ID);
        account.setEmail(EMAIL);
        account.setUsername(username);
        Project project = new Project();
        ProjectDto projectDto = new ProjectDto();
        ProjectMember projectMember = new ProjectMember();
        projectMember.setProjectMemberId(PROJECT_MEMBER_ID);
        projectMember.setAccountId(ACCOUNT_ID);
        projectMember.setWorkspaceId(WORKSPACE_ID);
        projectMember.setProjectId(PROJECT_ID);
        projectMember.setRole(ProjectMemberRoleType.GUEST);
        projectMember.setCreatedDate(createdDate);
        projectMember.setAccount(account);
        projectMember.setProject(project);
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        ProjectMemberDto result = converter.map(projectMember);

        assertThat(result.getProjectMemberId()).isEqualTo(PROJECT_MEMBER_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRoleType.GUEST);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        AccountDto accountDto = result.getAccount();
        assertThat(accountDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountDto.getEmail()).isEqualTo(EMAIL);
        assertThat(accountDto.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getProject()).isSameAs(projectDto);
    }

    @Test
    void should_map_star_only_to_membership_dto_of_current_account() {
        ProjectMember projectMember = new ProjectMember();
        projectMember.setProjectId(PROJECT_ID);
        projectMember.setIsStarred(true);

        CurrentAccountProjectMembershipDto result = converter.mapToCurrentAccountProjectMembershipDto(projectMember);

        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getIsStarred()).isTrue();
    }

    @Test
    void should_map_project_member_to_null_dto_when_project_member_is_null() {
        ProjectMember projectMember = null;

        ProjectMemberDto result = converter.map(projectMember);

        assertThat(result).isNull();
    }

    @Test
    void should_map_add_vo_to_entity() {
        ProjectMemberAddVo projectMemberAddVo = ProjectMemberAddVo.builder()
                .accountId(ACCOUNT_ID)
                .projectId(PROJECT_ID)
                .role(ProjectMemberRoleType.ADMIN)
                .build();

        ProjectMember result = converter.map(projectMemberAddVo);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
        assertThat(result.getIsStarred()).isFalse();
    }

    @Test
    void should_map_null_add_vo_to_null_entity() {
        ProjectMemberAddVo projectMemberAddVo = null;

        ProjectMember result = converter.map(projectMemberAddVo);

        assertThat(result).isNull();
    }

    @Test
    void should_map_add_request_to_add_vo() {
        AddProjectMemberRequest request = new AddProjectMemberRequest();
        request.setAccountId(ACCOUNT_ID);
        request.setProjectId(PROJECT_ID);
        request.setRole(ProjectMemberRoleType.MEMBER);

        ProjectMemberAddVo result = converter.map(request);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
    }

    @Test
    void should_map_null_add_request_to_null_vo() {
        AddProjectMemberRequest request = null;

        ProjectMemberAddVo result = converter.map(request);

        assertThat(result).isNull();
    }
}
