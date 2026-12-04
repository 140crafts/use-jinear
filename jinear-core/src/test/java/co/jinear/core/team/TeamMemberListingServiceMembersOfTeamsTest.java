package co.jinear.core.team;

import co.jinear.core.converter.team.TeamMemberConverter;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.repository.TeamMemberRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.team.member.TeamMemberListingService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TeamMemberListingServiceMembersOfTeamsTest {

    private final TeamMemberRepository teamMemberRepository = Mockito.mock(TeamMemberRepository.class);
    private final TeamMemberListingService teamMemberListingService = new TeamMemberListingService(
            teamMemberRepository,
            Mockito.mock(AccountRetrieveService.class),
            Mockito.mock(MediaRetrieveService.class),
            Mockito.mock(TeamMemberConverter.class));

    @Test
    void anAccountWithoutTeamsGetsAnEmptyPageWithoutAQuery() {
        Page<TeamMemberDto> membersOfTeams = teamMemberListingService.retrieveMembersOfTeamsInTeamAndUsernameOrder("ws-1", List.of(), 0);

        assertThat(membersOfTeams).isEmpty();
        Mockito.verifyNoInteractions(teamMemberRepository);
    }
}
