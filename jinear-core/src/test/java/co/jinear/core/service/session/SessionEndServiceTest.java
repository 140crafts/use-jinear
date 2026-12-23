package co.jinear.core.service.session;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SessionEndServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String CURRENT_SESSION_ID = "session-current";
    private static final String OTHER_SESSION_ID = "session-other";

    @Mock
    private SessionListingService sessionListingService;
    @Mock
    private SessionInfoUpdateService sessionInfoUpdateService;
    @Mock
    private SessionStateService sessionStateService;

    private SessionEndService sessionEndService;

    @BeforeEach
    void setUp() {
        sessionEndService = new SessionEndService(
                sessionListingService,
                sessionInfoUpdateService,
                sessionStateService
        );
    }

    @Test
    void should_update_the_database_before_the_cache() {
        sessionEndService.endSession(ACCOUNT_ID, CURRENT_SESSION_ID, SessionEndReason.LOGOUT);

        InOrder inOrder = Mockito.inOrder(sessionInfoUpdateService, sessionStateService);
        inOrder.verify(sessionInfoUpdateService).endSessions(ACCOUNT_ID, List.of(CURRENT_SESSION_ID), SessionEndReason.LOGOUT);
        inOrder.verify(sessionStateService).markSessionStatesAsEnded(List.of(CURRENT_SESSION_ID));
    }

    @Test
    void should_end_one_active_browser_session() {
        givenActiveSessions(CURRENT_SESSION_ID, OTHER_SESSION_ID);

        sessionEndService.endActiveBrowserSession(ACCOUNT_ID, OTHER_SESSION_ID, SessionEndReason.ENDED_BY_USER);

        verify(sessionInfoUpdateService).endSessions(ACCOUNT_ID, List.of(OTHER_SESSION_ID), SessionEndReason.ENDED_BY_USER);
        verify(sessionStateService).markSessionStatesAsEnded(List.of(OTHER_SESSION_ID));
    }

    @Test
    void should_refuse_a_session_that_is_not_an_active_browser_session_of_the_account() {
        givenActiveSessions(CURRENT_SESSION_ID);

        assertThatThrownBy(() -> sessionEndService.endActiveBrowserSession(ACCOUNT_ID, OTHER_SESSION_ID, SessionEndReason.ENDED_BY_USER))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(sessionInfoUpdateService, sessionStateService);
    }

    @Test
    void should_keep_the_current_session_when_other_sessions_end() {
        givenActiveSessions(CURRENT_SESSION_ID, OTHER_SESSION_ID);

        sessionEndService.endOtherBrowserSessions(ACCOUNT_ID, CURRENT_SESSION_ID, SessionEndReason.PASSWORD_CHANGED);

        verify(sessionInfoUpdateService).endSessions(ACCOUNT_ID, List.of(OTHER_SESSION_ID), SessionEndReason.PASSWORD_CHANGED);
    }

    @Test
    void should_do_nothing_when_there_is_no_other_session() {
        givenActiveSessions(CURRENT_SESSION_ID);

        sessionEndService.endOtherBrowserSessions(ACCOUNT_ID, CURRENT_SESSION_ID, SessionEndReason.PASSWORD_CHANGED);

        verifyNoInteractions(sessionInfoUpdateService, sessionStateService);
    }

    @Test
    void should_end_all_active_browser_sessions() {
        givenActiveSessions(CURRENT_SESSION_ID, OTHER_SESSION_ID);

        sessionEndService.endAllBrowserSessions(ACCOUNT_ID, SessionEndReason.PASSWORD_RESET);

        verify(sessionInfoUpdateService).endSessions(ACCOUNT_ID, List.of(CURRENT_SESSION_ID, OTHER_SESSION_ID), SessionEndReason.PASSWORD_RESET);
    }

    private void givenActiveSessions(String... sessionInfoIds) {
        when(sessionListingService.retrieveActiveBrowserSessionIds(ACCOUNT_ID)).thenReturn(List.of(sessionInfoIds));
    }
}
