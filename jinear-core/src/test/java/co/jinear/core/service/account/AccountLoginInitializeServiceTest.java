package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.auth.AuthVo;
import co.jinear.core.model.vo.mail.LoginMailVo;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import co.jinear.core.service.mail.MailService;
import co.jinear.core.service.token.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountLoginInitializeServiceTest extends BaseTest {

    private static final String EMAIL = "user@jinear.test";
    private static final String EXISTING_CSRF = "existing-csrf";
    private static final Long EMAIL_LOGIN_TTL = 30L * 60 * 1000;
    private static final String EMAIL_CODE_PATTERN = "\\d{6}";

    @Mock
    private TokenService tokenService;
    @Mock
    private MailService mailService;

    private AccountLoginInitializeService accountLoginInitializeService;

    @BeforeEach
    void setUp() {
        accountLoginInitializeService = new AccountLoginInitializeService(
                tokenService,
                mailService
        );
    }

    @Test
    void should_reuse_csrf_of_live_login_token_without_sending_mail() {
        AuthVo authVo = buildAuthVo();
        TokenDto tokenDto = new TokenDto();
        tokenDto.setUniqueToken(EXISTING_CSRF);
        when(tokenService.retrieveValidTokenWithRelatedObject(EMAIL, TokenType.EMAIL_LOGIN)).thenReturn(Optional.of(tokenDto));

        AuthVo result = accountLoginInitializeService.emailLoginTokenRequest(authVo);

        assertThat(result.getCsrf()).isEqualTo(EXISTING_CSRF);
        verify(tokenService, Mockito.never()).generateToken(any(GenerateTokenVo.class));
        verifyNoInteractions(mailService);
    }

    @Test
    void should_generate_login_token_and_send_code_mail_when_there_is_no_live_token() throws Exception {
        AuthVo authVo = buildAuthVo();
        when(tokenService.retrieveValidTokenWithRelatedObject(EMAIL, TokenType.EMAIL_LOGIN)).thenReturn(Optional.empty());

        AuthVo result = accountLoginInitializeService.emailLoginTokenRequest(authVo);

        ArgumentCaptor<GenerateTokenVo> tokenCaptor = ArgumentCaptor.forClass(GenerateTokenVo.class);
        ArgumentCaptor<LoginMailVo> mailCaptor = ArgumentCaptor.forClass(LoginMailVo.class);
        InOrder inOrder = Mockito.inOrder(tokenService, mailService);
        inOrder.verify(tokenService).retrieveValidTokenWithRelatedObject(EMAIL, TokenType.EMAIL_LOGIN);
        inOrder.verify(tokenService).generateToken(tokenCaptor.capture());
        inOrder.verify(mailService).sendLoginMail(mailCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        GenerateTokenVo generateTokenVo = tokenCaptor.getValue();
        LoginMailVo loginMailVo = mailCaptor.getValue();
        assertThat(result.getCsrf()).isNotBlank();
        assertThat(generateTokenVo.getRelatedObject()).isEqualTo(EMAIL);
        assertThat(generateTokenVo.getTokenType()).isEqualTo(TokenType.EMAIL_LOGIN);
        assertThat(generateTokenVo.getUniqueToken()).isEqualTo(result.getCsrf());
        assertThat(generateTokenVo.getCommonToken()).matches(EMAIL_CODE_PATTERN);
        assertThat(generateTokenVo.getTtl()).isEqualTo(EMAIL_LOGIN_TTL);
        assertThat(loginMailVo.getEmail()).isEqualTo(EMAIL);
        assertThat(loginMailVo.getPreferredLocale()).isEqualTo(LocaleType.TR);
        assertThat(loginMailVo.getEmailCode()).isEqualTo(generateTokenVo.getCommonToken());
    }

    @Test
    void should_return_csrf_when_login_mail_cannot_be_sent() throws Exception {
        AuthVo authVo = buildAuthVo();
        when(tokenService.retrieveValidTokenWithRelatedObject(EMAIL, TokenType.EMAIL_LOGIN)).thenReturn(Optional.empty());
        doThrow(new RuntimeException("smtp down")).when(mailService).sendLoginMail(any(LoginMailVo.class));

        AuthVo result = accountLoginInitializeService.emailLoginTokenRequest(authVo);

        assertThat(result.getCsrf()).isNotBlank();
        verify(tokenService).generateToken(any(GenerateTokenVo.class));
    }

    private AuthVo buildAuthVo() {
        AuthVo authVo = new AuthVo();
        authVo.setEmail(EMAIL);
        authVo.setLocale(LocaleType.TR);
        return authVo;
    }
}
