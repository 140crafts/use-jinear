package co.jinear.core.service.session;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.repository.SessionInfoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SessionClientNameServiceTest extends BaseTest {

    @Mock
    private SessionInfoRepository sessionInfoRepository;

    private SessionClientNameService sessionClientNameService;

    @BeforeEach
    void setUp() {
        sessionClientNameService = new SessionClientNameService(sessionInfoRepository);
    }

    @Test
    void should_read_every_session_once_and_return_client_names_by_session_id() {
        SessionInfo sessionInfo = new SessionInfo();
        sessionInfo.setSessionInfoId("session-1");
        sessionInfo.setClientName("Claude");
        when(sessionInfoRepository.findAllBySessionInfoIdInAndProviderAndClientNameIsNotNull(List.of("session-1", "session-2"), ProviderType.OAUTH_CONNECTION)).thenReturn(List.of(sessionInfo));

        Map<String, String> clientNames = sessionClientNameService.retrieveClientNamesOfConnectionSessions(Arrays.asList("session-1", null, "session-2", "session-1"));

        assertThat(clientNames).containsExactly(Map.entry("session-1", "Claude"));
    }

    @Test
    void should_not_read_the_database_when_there_is_no_session_id() {
        Map<String, String> clientNames = sessionClientNameService.retrieveClientNamesOfConnectionSessions(Collections.singletonList(null));

        assertThat(clientNames).isEmpty();
        verifyNoInteractions(sessionInfoRepository);
    }
}
