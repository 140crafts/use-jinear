package co.jinear.core.controller.account;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.workspace.AccountsWorkspacePerspectiveDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.response.account.AccountRetrieveResponse;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import co.jinear.core.system.JwtHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class InternalAccountControllerIT extends BaseIT {

    private static final String INTERNAL_ACCOUNT_URL = "/v1/internal/account/{accountId}";
    private static final String INTERNAL_SERVICE_ID = "it-internal-service";
    private static final String INTERNAL_ROLE = "ROLE_INTERNAL";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String WORKSPACE_ID = "it-workspace";

    @Autowired
    private JwtHelper jwtHelper;

    @Test
    void should_retrieve_account_for_internal_caller() {
        HttpHeaders internalHeaders = buildInternalHeaders();

        EntityExchangeResult<AccountRetrieveResponse> result = restTestClient.get()
                .uri(INTERNAL_ACCOUNT_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(internalHeaders))
                .exchange()
                .expectBody(AccountRetrieveResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        AccountDto accountDto = result.getResponseBody().getAccountDto();
        assertThat(result.getResponseBody().getSessionId()).isNull();
        assertThat(accountDto.getAccountId()).isEqualTo(MEMBER_ACCOUNT_ID);
        assertThat(accountDto.getUsername()).isEqualTo("member");
        assertThat(accountDto.getWorkspaces()).extracting(AccountsWorkspacePerspectiveDto::getWorkspaceId).containsExactly(WORKSPACE_ID);
    }

    @Test
    void should_refuse_internal_account_retrieval_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(INTERNAL_ACCOUNT_URL, MEMBER_ACCOUNT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private HttpHeaders buildInternalHeaders() {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(INTERNAL_ROLE));
        AuthResponseVo authResponseVo = new AuthResponseVo(INTERNAL_SERVICE_ID, LocaleType.EN, authorities);
        String token = jwtHelper.generateToken(authResponseVo, "session-of-" + INTERNAL_SERVICE_ID);
        HttpHeaders headers = buildGuestHeaders();
        headers.add(HttpHeaders.COOKIE, JwtHelper.JWT_COOKIE + "=" + token);
        return headers;
    }
}
