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
        return buildHeaders(accountId, authorities);
    }

    protected HttpHeaders buildAdminHeaders(String accountId) {
        List<GrantedAuthority> authorities = List.copyOf(RoleType.ADMIN.getGrantedAuthorities());
        return buildHeaders(accountId, authorities);
    }

    protected HttpHeaders buildGuestHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private HttpHeaders buildHeaders(String accountId, List<GrantedAuthority> authorities) {
        AuthResponseVo authResponseVo = new AuthResponseVo(accountId, LocaleType.EN, authorities);
        String token = jwtHelper.generateToken(authResponseVo, "session-of-" + accountId);
        HttpHeaders headers = buildGuestHeaders();
        headers.add(HttpHeaders.COOKIE, JwtHelper.JWT_COOKIE + "=" + token);
        return headers;
    }
}
