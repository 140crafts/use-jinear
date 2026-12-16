package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.response.oauth.OauthTokenResponse;
import co.jinear.core.system.oauth.OauthTokenHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthTokenIssueServiceTest extends BaseTest {

    private static final String CONNECTION_ID = "connection-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String CLIENT_ID = "client-1";
    private static final String ACCESS_TOKEN = "access-token";
    private static final String REFRESH_TOKEN = "refresh-id.refresh-secret";

    @Mock
    private OauthRefreshTokenService oauthRefreshTokenService;
    @Mock
    private OauthScopeService oauthScopeService;
    @Mock
    private OauthTokenHelper oauthTokenHelper;

    private OauthProperties oauthProperties;
    private OauthTokenIssueService oauthTokenIssueService;

    @BeforeEach
    void setUp() {
        oauthProperties = new OauthProperties();
        oauthProperties.setAccessTokenValidityMinutes(45);
        oauthTokenIssueService = new OauthTokenIssueService(
                oauthRefreshTokenService,
                oauthScopeService,
                oauthTokenHelper,
                oauthProperties
        );
    }

    @Test
    void should_issue_an_access_token_and_a_refresh_token_when_offline_access_was_granted() {
        Set<String> scopes = new LinkedHashSet<>(Set.of("tasks:read", "offline_access"));
        when(oauthRefreshTokenService.issue(CONNECTION_ID)).thenReturn(REFRESH_TOKEN);
        when(oauthTokenHelper.generateAccessToken(eq(ACCOUNT_ID), eq(CONNECTION_ID), eq(CLIENT_ID), eq(scopes), any(Date.class))).thenReturn(ACCESS_TOKEN);
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read offline_access");

        OauthTokenResponse response = oauthTokenIssueService.issue(buildConnection(), scopes);

        assertThat(response.getAccessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(response.getRefreshToken()).isEqualTo(REFRESH_TOKEN);
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(45L * 60);
        assertThat(response.getScope()).isEqualTo("tasks:read offline_access");
    }

    @Test
    void should_issue_no_refresh_token_without_offline_access() {
        Set<String> scopes = Set.of("tasks:read");
        when(oauthTokenHelper.generateAccessToken(eq(ACCOUNT_ID), eq(CONNECTION_ID), eq(CLIENT_ID), eq(scopes), any(Date.class))).thenReturn(ACCESS_TOKEN);
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read");

        OauthTokenResponse response = oauthTokenIssueService.issue(buildConnection(), scopes);

        assertThat(response.getAccessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(response.getRefreshToken()).isNull();
        verify(oauthRefreshTokenService, never()).issue(CONNECTION_ID);
    }

    @Test
    void should_return_the_given_refresh_token_without_issuing_a_new_one() {
        Set<String> scopes = Set.of("tasks:read", "offline_access");
        when(oauthTokenHelper.generateAccessToken(eq(ACCOUNT_ID), eq(CONNECTION_ID), eq(CLIENT_ID), eq(scopes), any(Date.class))).thenReturn(ACCESS_TOKEN);
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read offline_access");

        OauthTokenResponse response = oauthTokenIssueService.issue(buildConnection(), scopes, "rotated.secret");

        assertThat(response.getRefreshToken()).isEqualTo("rotated.secret");
        verify(oauthRefreshTokenService, never()).issue(CONNECTION_ID);
    }

    @Test
    void should_expire_the_access_token_after_the_configured_validity() {
        Set<String> scopes = Set.of("tasks:read");
        when(oauthTokenHelper.generateAccessToken(eq(ACCOUNT_ID), eq(CONNECTION_ID), eq(CLIENT_ID), eq(scopes), any(Date.class))).thenReturn(ACCESS_TOKEN);
        when(oauthScopeService.format(scopes)).thenReturn("tasks:read");
        long before = System.currentTimeMillis();

        oauthTokenIssueService.issue(buildConnection(), scopes, null);

        ArgumentCaptor<Date> expiresAt = ArgumentCaptor.forClass(Date.class);
        verify(oauthTokenHelper).generateAccessToken(eq(ACCOUNT_ID), eq(CONNECTION_ID), eq(CLIENT_ID), eq(scopes), expiresAt.capture());
        long expectedMinimum = before + 45L * 60 * 1000;
        assertThat(expiresAt.getValue().getTime()).isBetween(expectedMinimum, expectedMinimum + 60_000L);
    }

    private OauthConnectionDto buildConnection() {
        OauthConnectionDto connection = new OauthConnectionDto();
        connection.setOauthConnectionId(CONNECTION_ID);
        connection.setAccountId(ACCOUNT_ID);
        connection.setClientId(CLIENT_ID);
        return connection;
    }
}
