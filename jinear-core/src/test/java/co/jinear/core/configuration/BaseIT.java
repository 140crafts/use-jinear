package co.jinear.core.configuration;

import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "it"})
@Import(IntegrationTestConfiguration.class)
public abstract class BaseIT {

    @LocalServerPort
    private int port;

    @Autowired
    private JwtHelper jwtHelper;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JdbcTemplate baseJdbcTemplate;

    protected RestTestClient restTestClient;

    @BeforeEach
    void initializeRestTestClient() {
        restTestClient = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .configureMessageConverters(converters -> converters.registerDefaults().withJsonConverter(new JacksonJsonHttpMessageConverter(jsonMapper)))
                .build();
    }

    protected HttpHeaders buildMemberHeaders(String accountId) {
        List<GrantedAuthority> authorities = List.copyOf(RoleType.USER.getGrantedAuthorities());
        return buildHeaders(accountId, RoleType.USER, authorities);
    }

    protected HttpHeaders buildAdminHeaders(String accountId) {
        List<GrantedAuthority> authorities = List.copyOf(RoleType.ADMIN.getGrantedAuthorities());
        return buildHeaders(accountId, RoleType.ADMIN, authorities);
    }

    protected HttpHeaders buildGuestHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private HttpHeaders buildHeaders(String accountId, RoleType roleType, List<GrantedAuthority> authorities) {
        String sessionInfoId = "session-of-" + accountId;
        insertRoleIfMissing(accountId, roleType);
        insertSessionIfMissing(sessionInfoId, accountId);
        AuthResponseVo authResponseVo = new AuthResponseVo(accountId, LocaleType.EN, authorities);
        String token = jwtHelper.generateToken(authResponseVo, sessionInfoId);
        HttpHeaders headers = buildGuestHeaders();
        headers.add(HttpHeaders.COOKIE, JwtHelper.JWT_COOKIE + "=" + token);
        return headers;
    }

    private void insertRoleIfMissing(String accountId, RoleType roleType) {
        baseJdbcTemplate.update("""
                INSERT INTO account_role (account_id, role, idate)
                SELECT account_id, ?, CURRENT_TIMESTAMP FROM account
                WHERE account_id = ?
                  AND NOT EXISTS (SELECT 1 FROM account_role WHERE account_id = ? AND role = ? AND passive_id IS NULL)
                """, roleType.name(), accountId, accountId, roleType.name());
    }

    private void insertSessionIfMissing(String sessionInfoId, String accountId) {
        baseJdbcTemplate.update("""
                INSERT INTO session_info (session_info_id, account_id, provider, idate)
                SELECT new_session.session_info_id, new_session.account_id, 'PASSWORD_MAIL', CURRENT_TIMESTAMP
                FROM (SELECT CAST(? AS varchar) AS session_info_id, CAST(? AS varchar) AS account_id) new_session
                WHERE NOT EXISTS (SELECT 1 FROM session_info WHERE session_info_id = ?)
                """, sessionInfoId, accountId, sessionInfoId);
    }
}
