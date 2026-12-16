package co.jinear.core.converter.team;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.team.Team;
import co.jinear.core.model.entity.team.TeamMember;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.request.team.AddTeamMemberRequest;
import co.jinear.core.model.vo.team.member.TeamMemberAddVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TeamMemberConverterTest extends BaseTest {

    private static final String TEAM_MEMBER_ID = "team-member-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String EMAIL = "member@jinear.test";
    private static final String USERNAME = "member";

    @Mock
    private TeamDtoConverter teamDtoConverter;

    private TeamMemberConverter converter;

    @BeforeEach
    void setUp() {
        converter = new TeamMemberConverterImpl(teamDtoConverter);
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
        Team team = new Team();
        TeamDto teamDto = new TeamDto();
        TeamMember teamMember = new TeamMember();
        teamMember.setTeamMemberId(TEAM_MEMBER_ID);
        teamMember.setAccountId(ACCOUNT_ID);
        teamMember.setWorkspaceId(WORKSPACE_ID);
        teamMember.setTeamId(TEAM_ID);
        teamMember.setRole(TeamMemberRoleType.GUEST);
        teamMember.setCreatedDate(createdDate);
        teamMember.setAccount(account);
        teamMember.setTeam(team);
        when(teamDtoConverter.map(team)).thenReturn(teamDto);

        TeamMemberDto result = converter.map(teamMember);

        assertThat(result.getTeamMemberId()).isEqualTo(TEAM_MEMBER_ID);
        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getRole()).isEqualTo(TeamMemberRoleType.GUEST);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        AccountDto accountDto = result.getAccount();
        assertThat(accountDto.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountDto.getEmail()).isEqualTo(EMAIL);
        assertThat(accountDto.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTeam()).isSameAs(teamDto);
    }

    @Test
    void should_map_team_member_to_null_dto_when_team_member_is_null() {
        TeamMember teamMember = null;

        TeamMemberDto result = converter.map(teamMember);

        assertThat(result).isNull();
    }

    @Test
    void should_map_add_vo_to_entity() {
        TeamMemberAddVo teamMemberAddVo = TeamMemberAddVo.builder()
                .accountId(ACCOUNT_ID)
                .teamId(TEAM_ID)
                .role(TeamMemberRoleType.ADMIN)
                .build();

        TeamMember result = converter.map(teamMemberAddVo);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getRole()).isEqualTo(TeamMemberRoleType.ADMIN);
    }

    @Test
    void should_map_null_add_vo_to_null_entity() {
        TeamMemberAddVo teamMemberAddVo = null;

        TeamMember result = converter.map(teamMemberAddVo);

        assertThat(result).isNull();
    }

    @Test
    void should_map_add_request_to_add_vo() {
        AddTeamMemberRequest request = new AddTeamMemberRequest();
        request.setAccountId(ACCOUNT_ID);
        request.setTeamId(TEAM_ID);
        request.setRole(TeamMemberRoleType.MEMBER);

        TeamMemberAddVo result = converter.map(request);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getTeamId()).isEqualTo(TEAM_ID);
        assertThat(result.getRole()).isEqualTo(TeamMemberRoleType.MEMBER);
    }

    @Test
    void should_map_null_add_request_to_null_vo() {
        AddTeamMemberRequest request = null;

        TeamMemberAddVo result = converter.map(request);

        assertThat(result).isNull();
    }
}
