package co.jinear.core.controller.workspace;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class InternalWorkspaceTierControllerIT extends BaseIT {

    private static final String UPDATE_TIER_URL = "/v1/internal/workspace/tier/{workspaceId}/{workspaceTier}";
    private static final String INTERNAL_ACCOUNT_ID = "it-internal-service";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TIER_QUERY = "SELECT tier FROM workspace WHERE workspace_id = ?";

    @Autowired
    private JwtHelper jwtHelper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void should_update_workspace_tier_for_internal_caller() {
        EntityExchangeResult<BaseResponse> result = restTestClient.put()
                .uri(UPDATE_TIER_URL, WORKSPACE_ID, WorkspaceTier.PRO)
                .headers(headers -> headers.addAll(buildInternalHeaders()))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Integer tier = jdbcTemplate.queryForObject(TIER_QUERY, Integer.class, WORKSPACE_ID);
        assertThat(tier).isEqualTo(WorkspaceTier.PRO.getValue());
    }

    @Test
    void should_return_not_found_when_tier_update_targets_unknown_workspace() {
        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(UPDATE_TIER_URL, "no-such-workspace", WorkspaceTier.PRO)
                .headers(headers -> headers.addAll(buildInternalHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_refuse_tier_update_without_session() {
        EntityExchangeResult<Void> result = restTestClient.put()
                .uri(UPDATE_TIER_URL, WORKSPACE_ID, WorkspaceTier.PRO)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        Integer tier = jdbcTemplate.queryForObject(TIER_QUERY, Integer.class, WORKSPACE_ID);
        assertThat(tier).isEqualTo(WorkspaceTier.BASIC.getValue());
    }

    private HttpHeaders buildInternalHeaders() {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"));
        AuthResponseVo authResponseVo = new AuthResponseVo(INTERNAL_ACCOUNT_ID, LocaleType.EN, authorities);
        String token = jwtHelper.generateToken(authResponseVo, "session-of-" + INTERNAL_ACCOUNT_ID);
        HttpHeaders headers = buildGuestHeaders();
        headers.add(HttpHeaders.COOKIE, JwtHelper.JWT_COOKIE + "=" + token);
        return headers;
    }
}
