package co.jinear.core.service;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.auth.SessionCarrier;
import co.jinear.core.repository.SessionInfoRepository;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SessionInfoServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String ANONYMOUS_USER = "anonymousUser";
    private static final String JWT = "jwt-token";
    private static final String SESSION_INFO_ID = "session-info-1";
    private static final String CARRIED_SESSION_INFO_ID = "carried-session-info-1";

    @Mock
    private SessionInfoRepository sessionInfoRepository;
    @Mock
    private JwtHelper jwtHelper;

    private SessionInfoService sessionInfoService;

    @BeforeEach
    void setUp() {
        sessionInfoService = new SessionInfoService(
                sessionInfoRepository,
                jwtHelper
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void should_return_current_account_id_of_authenticated_principal() {
        authenticate(ACCOUNT_ID, JWT, List.of());

        assertThat(sessionInfoService.currentAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(sessionInfoService.currentAccountIdOptional()).contains(ACCOUNT_ID);
        assertThat(sessionInfoService.currentAccountIdInclAnonymous()).isEqualTo(ACCOUNT_ID);
    }

    @Test
    void should_throw_exception_when_there_is_no_authentication() {
        assertThatThrownBy(() -> sessionInfoService.currentAccountId())
                .isInstanceOf(BusinessException.class);
        assertThat(sessionInfoService.currentAccountIdOptional()).isEmpty();
        assertThatThrownBy(() -> sessionInfoService.currentAccountIdInclAnonymous())
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void should_treat_anonymous_user_as_no_account() {
        AnonymousAuthenticationToken anonymousAuthenticationToken = new AnonymousAuthenticationToken("key", ANONYMOUS_USER, List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        SecurityContextHolder.getContext().setAuthentication(anonymousAuthenticationToken);

        assertThatThrownBy(() -> sessionInfoService.currentAccountId())
                .isInstanceOf(BusinessException.class);
        assertThat(sessionInfoService.currentAccountIdOptional()).isEmpty();
        assertThat(sessionInfoService.currentAccountIdInclAnonymous()).isEqualTo(ANONYMOUS_USER);
    }

    @Test
    void should_save_session_info_with_provider_account_and_http_session() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        when(sessionInfoRepository.save(any(SessionInfo.class))).thenAnswer(invocation -> {
            SessionInfo sessionInfo = invocation.getArgument(0);
            sessionInfo.setSessionInfoId(SESSION_INFO_ID);
            return sessionInfo;
        });

        String sessionInfoId = sessionInfoService.initialize(ProviderType.OTP_MAIL, ACCOUNT_ID);

        assertThat(sessionInfoId).isEqualTo(SESSION_INFO_ID);
        ArgumentCaptor<SessionInfo> sessionInfoCaptor = ArgumentCaptor.forClass(SessionInfo.class);
        verify(sessionInfoRepository).save(sessionInfoCaptor.capture());
        SessionInfo saved = sessionInfoCaptor.getValue();
        assertThat(saved.getProvider()).isEqualTo(ProviderType.OTP_MAIL);
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getSessionId()).isEqualTo(request.getSession().getId());
    }

    @Test
    void should_accept_ownership_of_current_account_ignoring_case() {
        authenticate(ACCOUNT_ID, JWT, List.of());

        assertThatCode(() -> sessionInfoService.validateOwnership(ACCOUNT_ID.toUpperCase()))
                .doesNotThrowAnyException();
        assertThatCode(() -> sessionInfoService.validateOwnership(OTHER_ACCOUNT_ID, ACCOUNT_ID))
                .doesNotThrowAnyException();
    }

    @Test
    void should_throw_no_access_when_current_account_is_not_owner() {
        authenticate(ACCOUNT_ID, JWT, List.of());

        assertThatThrownBy(() -> sessionInfoService.validateOwnership(OTHER_ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> sessionInfoService.validateOwnership(OTHER_ACCOUNT_ID, "account-3"))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_retrieve_roles_without_role_prefix_and_without_permissions() {
        authenticate(ACCOUNT_ID, JWT, List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("process-reminder-job")));

        Set<String> roles = sessionInfoService.retrieveCurrentAccountRoles();

        assertThat(roles).containsExactlyInAnyOrder("USER", "ADMIN");
        assertThat(sessionInfoService.accountHasRole(RoleType.ADMIN)).isTrue();
        assertThat(sessionInfoService.accountHasRole(RoleType.SERVICE)).isFalse();
    }

    @Test
    void should_replace_authorities_of_current_authentication() {
        authenticate(ACCOUNT_ID, JWT, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));

        sessionInfoService.updateCurrentAccountRoles(authorities);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getPrincipal()).isEqualTo(ACCOUNT_ID);
        assertThat(authentication.getCredentials()).isEqualTo(JWT);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }

    @Test
    void should_read_session_id_and_locale_from_jwt_credentials() {
        authenticate(ACCOUNT_ID, JWT, List.of());
        when(jwtHelper.getSessionIdFromToken(JWT)).thenReturn(SESSION_INFO_ID);
        when(jwtHelper.getLocaleFromToken(JWT)).thenReturn(LocaleType.TR);

        assertThat(sessionInfoService.currentAccountSessionId()).isEqualTo(SESSION_INFO_ID);
        assertThat(sessionInfoService.currentAccountLocale()).contains(LocaleType.TR);
    }

    @Test
    void should_read_session_id_and_locale_from_session_carrier_before_jwt() {
        UsernamePasswordAuthenticationToken authenticationToken = authenticate(ACCOUNT_ID, JWT, List.of());
        authenticationToken.setDetails(new TestSessionCarrier(CARRIED_SESSION_INFO_ID, LocaleType.TR.name()));

        assertThat(sessionInfoService.currentAccountSessionId()).isEqualTo(CARRIED_SESSION_INFO_ID);
        assertThat(sessionInfoService.currentAccountLocale()).contains(LocaleType.TR);
        verifyNoInteractions(jwtHelper);
    }

    @Test
    void should_throw_exception_when_session_id_cannot_be_found() {
        authenticate(ACCOUNT_ID, null, List.of());

        assertThatThrownBy(() -> sessionInfoService.currentAccountSessionId())
                .isInstanceOf(BusinessException.class);
        assertThat(sessionInfoService.currentAccountLocale()).isEqualTo(Optional.empty());
    }

    private UsernamePasswordAuthenticationToken authenticate(String principal, String credentials, List<GrantedAuthority> authorities) {
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(principal, credentials, authorities);
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        return authenticationToken;
    }

    private record TestSessionCarrier(String sessionInfoId, String localeName) implements SessionCarrier {
    }
}
