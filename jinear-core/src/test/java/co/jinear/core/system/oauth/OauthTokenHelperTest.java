package co.jinear.core.system.oauth;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.oauth.OauthAccessTokenVo;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class OauthTokenHelperTest extends BaseTest {

    private static final String SECRET = "oauth-secret-used-only-in-tests-0123456789";
    private static final String SESSION_SECRET = "session-secret-used-only-in-tests-9876543210";
    private static final String RESOURCE = "https://api.jinear.test/mcp";
    private static final String ISSUER = "https://api.jinear.test";

    private OauthTokenHelper oauthTokenHelper;

    @BeforeEach
    void setUp() {
        oauthTokenHelper = buildHelper("", SECRET);
    }

    @Test
    void should_round_trip_an_access_token() {
        String token = oauthTokenHelper.generateAccessToken("account-1", "connection-1", "https://claude.ai/client.json",
                Set.of("tasks:read", "tasks:write"), inOneHour());

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().getAccountId()).isEqualTo("account-1");
        assertThat(parsed.get().getConnectionId()).isEqualTo("connection-1");
        assertThat(parsed.get().getClientId()).isEqualTo("https://claude.ai/client.json");
        assertThat(parsed.get().getScopes()).containsExactlyInAnyOrder("tasks:read", "tasks:write");
        assertThat(parsed.get().getExpiresAt()).isNotNull();
    }

    @Test
    void should_parse_a_token_without_scopes_as_an_empty_scope_set() {
        String token = oauthTokenHelper.generateAccessToken("account-1", "connection-1", "client", Set.of(), inOneHour());

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().getScopes()).isEmpty();
    }

    @Test
    void should_reject_a_token_minted_for_another_resource() {
        String foreign = Jwts.builder()
                .setClaims(new HashMap<>(Map.of("scope", "tasks:read")))
                .setIssuer(ISSUER)
                .setSubject("account-1")
                .setAudience("https://someone-else.example/mcp")
                .setExpiration(inOneHour())
                .signWith(SignatureAlgorithm.HS512, SECRET.getBytes(StandardCharsets.UTF_8))
                .compact();

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(foreign);

        assertThat(parsed).isEmpty();
    }

    @Test
    void should_reject_a_token_minted_by_another_issuer() {
        String foreign = Jwts.builder()
                .setClaims(new HashMap<>(Map.of("scope", "tasks:read")))
                .setIssuer("https://not-us.example")
                .setSubject("account-1")
                .setAudience(RESOURCE)
                .setExpiration(inOneHour())
                .signWith(SignatureAlgorithm.HS512, SECRET.getBytes(StandardCharsets.UTF_8))
                .compact();

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(foreign);

        assertThat(parsed).isEmpty();
    }

    @Test
    void should_reject_a_token_signed_with_another_secret() {
        String sessionToken = Jwts.builder()
                .setSubject("account-1")
                .setAudience(RESOURCE)
                .setExpiration(inOneHour())
                .signWith(SignatureAlgorithm.HS512, "the-session-secret".getBytes(StandardCharsets.UTF_8))
                .compact();

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(sessionToken);

        assertThat(parsed).isEmpty();
    }

    @Test
    void should_reject_an_unsigned_token() {
        String unsigned = Jwts.builder()
                .setIssuer(ISSUER)
                .setSubject("account-1")
                .setAudience(RESOURCE)
                .setExpiration(inOneHour())
                .compact();

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(unsigned);

        assertThat(parsed).isEmpty();
    }

    @Test
    void should_reject_a_tampered_token() {
        String token = oauthTokenHelper.generateAccessToken("account-1", "connection-1", "client", Set.of("tasks:read"), inOneHour());
        char replacement = token.charAt(40) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, 40) + replacement + token.substring(41);

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(tampered);

        assertThat(parsed).isEmpty();
    }

    @Test
    void should_reject_an_expired_token() {
        String expired = oauthTokenHelper.generateAccessToken("account-1", "connection-1", "client",
                Set.of("tasks:read"), new Date(System.currentTimeMillis() - 60_000));

        Optional<OauthAccessTokenVo> parsed = oauthTokenHelper.parseAccessToken(expired);

        assertThat(parsed).isEmpty();
    }

    @Test
    void should_reject_garbage() {
        assertThat(oauthTokenHelper.parseAccessToken(null)).isEmpty();
        assertThat(oauthTokenHelper.parseAccessToken("")).isEmpty();
        assertThat(oauthTokenHelper.parseAccessToken("   ")).isEmpty();
        assertThat(oauthTokenHelper.parseAccessToken("not-a-jwt")).isEmpty();
    }

    @Test
    void should_derive_a_signing_key_from_the_session_secret_when_no_oauth_secret_is_set() {
        OauthTokenHelper derived = buildHelper(SESSION_SECRET, "");

        String token = derived.generateAccessToken("account-1", "connection-1", "client", Set.of("tasks:read"), inOneHour());
        Optional<OauthAccessTokenVo> parsed = derived.parseAccessToken(token);

        assertThat(parsed).isPresent();
        String signedWithTheSessionSecret = Jwts.builder()
                .setClaims(new HashMap<>(Map.of("scope", "tasks:read")))
                .setIssuer(ISSUER)
                .setSubject("account-1")
                .setAudience(RESOURCE)
                .setExpiration(inOneHour())
                .signWith(SignatureAlgorithm.HS512, SESSION_SECRET.getBytes(StandardCharsets.UTF_8))
                .compact();
        assertThat(derived.parseAccessToken(signedWithTheSessionSecret)).isEmpty();
    }

    @Test
    void should_derive_the_key_when_the_oauth_secret_is_blank() {
        OauthTokenHelper derived = buildHelper(SESSION_SECRET, "   ");
        OauthTokenHelper sameDerived = buildHelper(SESSION_SECRET, "");

        String token = derived.generateAccessToken("account-1", "connection-1", "client", Set.of("tasks:read"), inOneHour());
        Optional<OauthAccessTokenVo> parsed = sameDerived.parseAccessToken(token);

        assertThat(parsed).isPresent();
    }

    @Test
    void should_not_accept_a_token_of_one_key_under_another_key() {
        OauthTokenHelper other = buildHelper("", "another-oauth-secret-used-only-in-tests-0000");
        String token = oauthTokenHelper.generateAccessToken("account-1", "connection-1", "client", Set.of("tasks:read"), inOneHour());

        Optional<OauthAccessTokenVo> parsed = other.parseAccessToken(token);

        assertThat(parsed).isEmpty();
    }

    private OauthTokenHelper buildHelper(String sessionSecret, String oauthSecret) {
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl(ISSUER);
        McpProperties mcpProperties = new McpProperties();
        mcpProperties.setResourceUrl(RESOURCE);
        OauthTokenHelper helper = new OauthTokenHelper(oauthProperties, mcpProperties);
        ReflectionTestUtils.setField(helper, "configuredSecret", oauthSecret);
        ReflectionTestUtils.setField(helper, "sessionSecret", sessionSecret);
        ReflectionTestUtils.invokeMethod(helper, "resolveSigningKey");
        return helper;
    }

    private Date inOneHour() {
        return new Date(System.currentTimeMillis() + 3_600_000);
    }
}
