package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.entity.project.ProjectMember;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.vo.project.member.ProjectMemberAddVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ProjectMemberConverterTest extends BaseTest {

    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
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
    void should_map_team_member_to_dto_with_account_username_and_team() {
        Date createdDate = new Date(1_000L);
        Username username = new Username();
        username.setUsername(USERNAME);
        Account account = new Account();
        account.setAccountId(ACCOUNT_ID);
        account.setEmail(EMAIL);
        account.setUsername(username);
        Project project = new Project();
        TeamDto teamDto = new TeamDto();
        ProjectMember projectMember = new ProjectMember();
        projectMember.setTeamMemberId(TEAM_MEMBER_ID);
        projectMember.setAccountId(ACCOUNT_ID);
        projectMember.setWorkspaceId(WORKSPACE_ID);
        projectMember.setTeamId(TEAM_ID);
        projectMember.setRole(ProjectMemberRoleType.GUEST);
        projectMember.setCreatedDate(createdDate);
        projectMember.setAccount(account);
        projectMember.setTeam(project);
        when(projectDtoConverter.map(project)).thenReturn(teamDto);

        TeamMemberDto result = converter.map(projectMember);

        assertThat(result.getTeamMemberId()).isEqualTo(TEAM_MEMBER_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRoleType.GUEST);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        AccountDto accountDto = result.getAccount();
        assertThat(accountDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountDto.getEmail()).isEqualTo(EMAIL);
        assertThat(accountDto.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTeam()).isSameAs(teamDto);
    }

    @Test
    void should_map_team_member_to_null_dto_when_team_member_is_null() {
        ProjectMember projectMember = null;

        TeamMemberDto result = converter.map(projectMember);

        assertThat(result).isNull();
    }

    @Test
    void should_map_add_vo_to_entity() {
        ProjectMemberAddVo projectMemberAddVo = ProjectMemberAddVo.builder()
                .accountId(ACCOUNT_ID)
                .teamId(TEAM_ID)
                .role(ProjectMemberRoleType.ADMIN)
                .build();

        ProjectMember result = converter.map(projectMemberAddVo);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRoleType.ADMIN);
    }

    @Test
    void should_map_null_add_vo_to_null_entity() {
        ProjectMemberAddVo projectMemberAddVo = null;

        ProjectMember result = converter.map(projectMemberAddVo);

        assertThat(result).isNull();
    }

    @Test
    void should_map_add_request_to_add_vo() {
        AddTeamMemberRequest request = new AddTeamMemberRequest();
        request.setAccountId(ACCOUNT_ID);
        request.setTeamId(TEAM_ID);
        request.setRole(ProjectMemberRoleType.MEMBER);

        ProjectMemberAddVo result = converter.map(request);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRoleType.MEMBER);
    }

    @Test
    void should_map_null_add_request_to_null_vo() {
        AddTeamMemberRequest request = null;

        ProjectMemberAddVo result = converter.map(request);

        assertThat(result).isNull();
    }
}
