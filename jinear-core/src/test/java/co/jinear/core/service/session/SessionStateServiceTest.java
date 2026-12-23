package co.jinear.core.service.session;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.vo.auth.SessionStateVo;
import co.jinear.core.repository.SessionInfoRepository;
import co.jinear.core.repository.cache.session.SessionStateCacheRepository;
import co.jinear.core.service.account.AccountRetrieveService;
import co.jinear.core.service.account.AccountRoleService;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SessionStateServiceTest extends BaseTest {

    private static final String SESSION_INFO_ID = "session-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private SessionInfoRepository sessionInfoRepository;
    @Mock
    private SessionStateCacheRepository sessionStateCacheRepository;
    @Mock
    private SessionInfoUpdateService sessionInfoUpdateService;
    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountRoleService accountRoleService;

    private SessionStateService sessionStateService;

    @BeforeEach
    void setUp() {
        sessionStateService = new SessionStateService(
                sessionInfoRepository,
                sessionStateCacheRepository,
                sessionInfoUpdateService,
                accountRetrieveService,
                accountRoleService
        );
    }

    @Test
    void should_use_the_cached_state_without_reading_the_database() {
        SessionStateVo cached = buildCachedState();
        when(sessionStateCacheRepository.retrieve(SESSION_INFO_ID)).thenReturn(Optional.of(cached));

        Optional<SessionStateVo> state = sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID);

        assertThat(state).containsSame(cached);
        verifyNoInteractions(sessionInfoRepository, sessionInfoUpdateService, accountRoleService);
    }

    @Test
    void should_refuse_a_cached_state_that_is_ended_expired_or_of_another_account() {
        SessionStateVo ended = new SessionStateVo();
        ended.setEnded(true);
        SessionStateVo expired = buildCachedState();
        expired.setExpiresAtMillis(System.currentTimeMillis() - 1000);
        SessionStateVo ofAnotherAccount = buildCachedState();
        ofAnotherAccount.setAccountId("account-2");
        when(sessionStateCacheRepository.retrieve(SESSION_INFO_ID)).thenReturn(Optional.of(ended), Optional.of(expired), Optional.of(ofAnotherAccount));

        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isEmpty();
        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isEmpty();
        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isEmpty();
        verifyNoInteractions(sessionInfoRepository);
    }

    @Test
    void should_load_the_state_with_current_roles_from_the_database_and_cache_it() {
        SessionInfo sessionInfo = givenStoredSession();
        Date expiresAt = DateHelper.addDays(DateHelper.now(), 10);
        sessionInfo.setExpiresAt(expiresAt);
        givenActiveAccountWithUserRole();

        Optional<SessionStateVo> state = sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID);

        assertThat(state).isPresent();
        assertThat(state.get().getAuthorities()).contains("ROLE_USER");
        assertThat(state.get().getExpiresAtMillis()).isEqualTo(expiresAt.getTime());
        verify(sessionStateCacheRepository).storeActiveIfAbsent(state.get());
        verify(sessionInfoUpdateService).updateLastActive(SESSION_INFO_ID);
    }

    @Test
    void should_not_update_last_active_again_within_five_minutes() {
        SessionInfo sessionInfo = givenStoredSession();
        sessionInfo.setLastActiveAt(DateHelper.now());
        givenActiveAccountWithUserRole();

        sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID);

        verifyNoInteractions(sessionInfoUpdateService);
    }

    @Test
    void should_refuse_an_unknown_session() {
        when(sessionInfoRepository.findById(SESSION_INFO_ID)).thenReturn(Optional.empty());

        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isEmpty();
        verify(sessionStateCacheRepository, never()).storeActiveIfAbsent(any(SessionStateVo.class));
    }

    @Test
    void should_refuse_an_ended_session_without_caching_it() {
        SessionInfo sessionInfo = givenStoredSession();
        sessionInfo.setEndedAt(DateHelper.now());

        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isEmpty();
        verify(sessionStateCacheRepository, never()).storeActiveIfAbsent(any(SessionStateVo.class));
        verifyNoInteractions(sessionInfoUpdateService);
    }

    @Test
    void should_refuse_the_session_of_a_deleted_account() {
        givenStoredSession();
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(false);

        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isEmpty();
        verifyNoInteractions(sessionInfoUpdateService);
    }

    @Test
    void should_read_the_database_when_the_cache_is_not_reachable() {
        givenStoredSession();
        givenActiveAccountWithUserRole();
        when(sessionStateCacheRepository.retrieve(SESSION_INFO_ID)).thenThrow(new RedisConnectionFailureException("down"));
        doThrow(new RedisConnectionFailureException("down")).when(sessionStateCacheRepository).storeActiveIfAbsent(any(SessionStateVo.class));

        assertThat(sessionStateService.retrieveActiveSessionState(SESSION_INFO_ID, ACCOUNT_ID)).isPresent();
    }

    @Test
    void should_store_an_ended_state_for_every_ended_session() {
        ArgumentCaptor<SessionStateVo> stateCaptor = ArgumentCaptor.forClass(SessionStateVo.class);

        sessionStateService.markSessionStatesAsEnded(List.of(SESSION_INFO_ID, "session-2"));

        verify(sessionStateCacheRepository, times(2)).storeEnded(stateCaptor.capture());
        assertThat(stateCaptor.getAllValues()).extracting(SessionStateVo::getSessionInfoId).containsExactly(SESSION_INFO_ID, "session-2");
        assertThat(stateCaptor.getAllValues()).allMatch(SessionStateVo::isEnded);
    }

    @Test
    void should_not_fail_ending_when_the_cache_is_not_reachable() {
        doThrow(new RedisConnectionFailureException("down")).when(sessionStateCacheRepository).storeEnded(any(SessionStateVo.class));

        assertThatCode(() -> sessionStateService.markSessionStatesAsEnded(List.of(SESSION_INFO_ID))).doesNotThrowAnyException();
    }

    @Test
    void should_evict_the_states_of_all_sessions_of_an_account() {
        SessionInfo sessionInfo = buildSessionInfo();
        when(sessionInfoRepository.findAllByAccountIdAndEndedAtIsNull(ACCOUNT_ID)).thenReturn(List.of(sessionInfo));

        sessionStateService.evictSessionStatesOfAccount(ACCOUNT_ID);

        verify(sessionStateCacheRepository).removeAll(List.of(SESSION_INFO_ID));
    }

    @Test
    void should_not_touch_the_cache_when_an_account_has_no_session() {
        when(sessionInfoRepository.findAllByAccountIdAndEndedAtIsNull(anyString())).thenReturn(List.of());

        sessionStateService.evictSessionStatesOfAccount(ACCOUNT_ID);

        verify(sessionStateCacheRepository, never()).removeAll(anyList());
    }

    private SessionInfo givenStoredSession() {
        SessionInfo sessionInfo = buildSessionInfo();
        when(sessionInfoRepository.findById(SESSION_INFO_ID)).thenReturn(Optional.of(sessionInfo));
        return sessionInfo;
    }

    private void givenActiveAccountWithUserRole() {
        when(accountRetrieveService.isAccountActive(ACCOUNT_ID)).thenReturn(true);
        when(accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID)).thenReturn(List.copyOf(RoleType.USER.getGrantedAuthorities()));
    }

    private SessionInfo buildSessionInfo() {
        SessionInfo sessionInfo = new SessionInfo();
        sessionInfo.setSessionInfoId(SESSION_INFO_ID);
        sessionInfo.setAccountId(ACCOUNT_ID);
        return sessionInfo;
    }

    private SessionStateVo buildCachedState() {
        SessionStateVo sessionStateVo = new SessionStateVo();
        sessionStateVo.setSessionInfoId(SESSION_INFO_ID);
        sessionStateVo.setAccountId(ACCOUNT_ID);
        sessionStateVo.setAuthorities(List.of("ROLE_USER"));
        return sessionStateVo;
    }
}
