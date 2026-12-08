package co.jinear.core.service.token;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.token.TokenConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.entity.token.Token;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.model.vo.passive.CreatePassiveVo;
import co.jinear.core.model.vo.token.GenerateTokenVo;
import co.jinear.core.repository.TokenRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TokenServiceTest extends BaseTest {

    private static final String TOKEN_ID = "token-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String RELATED_OBJECT = "user@jinear.test";
    private static final String UNIQUE_TOKEN = "unique-token-1";
    private static final String COMMON_TOKEN = "123456";
    private static final Long TTL = 30L * 60 * 1000;
    private static final Long EXPIRES_AT = 4_102_444_800_000L;
    private static final Long ATTEMPT_PENALTY_MILLIS = 10L * 60 * 1000;

    @Mock
    private TokenRepository tokenRepository;
    @Mock
    private PassiveService passiveService;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        TokenConverter tokenConverter = Mappers.getMapper(TokenConverter.class);
        tokenService = new TokenService(
                tokenRepository,
                passiveService,
                tokenConverter
        );
    }

    @Test
    void should_charge_attempt_with_ten_minute_penalty() {
        givenChargedTokenCount(1);

        assertThatCode(() -> tokenService.chargeAttempt(TOKEN_ID))
                .doesNotThrowAnyException();
    }

    @Test
    void should_reject_attempt_on_token_that_cannot_be_charged() {
        givenChargedTokenCount(0);

        assertThatThrownBy(() -> tokenService.chargeAttempt(TOKEN_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_charge_attempt_against_current_time() {
        long before = System.currentTimeMillis();
        givenChargedTokenCount(1);

        tokenService.chargeAttempt(TOKEN_ID);

        ArgumentCaptor<Long> nowCaptor = ArgumentCaptor.forClass(Long.class);
        verify(tokenRepository).chargeAttempt(eq(TOKEN_ID), eq(ATTEMPT_PENALTY_MILLIS), nowCaptor.capture());
        assertThat(nowCaptor.getValue()).isBetween(before, System.currentTimeMillis());
    }

    @Test
    void should_generate_token_that_expires_after_ttl() {
        GenerateTokenVo generateTokenVo = GenerateTokenVo.builder()
                .relatedObject(RELATED_OBJECT)
                .tokenType(TokenType.EMAIL_LOGIN)
                .uniqueToken(UNIQUE_TOKEN)
                .commonToken(COMMON_TOKEN)
                .ttl(TTL)
                .build();
        when(tokenRepository.save(any(Token.class))).thenAnswer(invocation -> {
            Token token = invocation.getArgument(0);
            token.setTokenId(TOKEN_ID);
            return token;
        });
        long before = System.currentTimeMillis();

        TokenDto tokenDto = tokenService.generateToken(generateTokenVo);

        assertThat(tokenDto.getTokenId()).isEqualTo(TOKEN_ID);
        assertThat(tokenDto.getRelatedObject()).isEqualTo(RELATED_OBJECT);
        assertThat(tokenDto.getTokenType()).isEqualTo(TokenType.EMAIL_LOGIN);
        assertThat(tokenDto.getUniqueToken()).isEqualTo(UNIQUE_TOKEN);
        assertThat(tokenDto.getCommonToken()).isEqualTo(COMMON_TOKEN);
        assertThat(tokenDto.getExpiresAt()).isBetween(before + TTL, System.currentTimeMillis() + TTL);
    }

    @Test
    void should_generate_token_without_expiry_when_ttl_is_missing() {
        GenerateTokenVo generateTokenVo = GenerateTokenVo.builder()
                .relatedObject(RELATED_OBJECT)
                .tokenType(TokenType.EMAIL_LOGIN)
                .uniqueToken(UNIQUE_TOKEN)
                .build();
        when(tokenRepository.save(any(Token.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TokenDto tokenDto = tokenService.generateToken(generateTokenVo);

        assertThat(tokenDto.getExpiresAt()).isNull();
    }

    @Test
    void should_retrieve_valid_token_not_expired_at_current_time() {
        Token token = buildToken();
        ArgumentCaptor<Long> nowCaptor = ArgumentCaptor.forClass(Long.class);
        long before = System.currentTimeMillis();
        when(tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull(eq(UNIQUE_TOKEN), eq(TokenType.EMAIL_LOGIN), nowCaptor.capture())).thenReturn(Optional.of(token));

        TokenDto tokenDto = tokenService.retrieveValidToken(UNIQUE_TOKEN, TokenType.EMAIL_LOGIN);

        assertThat(tokenDto.getTokenId()).isEqualTo(TOKEN_ID);
        assertThat(nowCaptor.getValue()).isBetween(before, System.currentTimeMillis());
    }

    @Test
    void should_throw_not_found_when_valid_token_does_not_exist() {
        when(tokenRepository.findByUniqueTokenAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNull(eq(UNIQUE_TOKEN), eq(TokenType.EMAIL_LOGIN), anyLong())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tokenService.retrieveValidToken(UNIQUE_TOKEN, TokenType.EMAIL_LOGIN))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_latest_valid_token_of_related_object() {
        Token token = buildToken();
        when(tokenRepository.findFirstByRelatedObjectAndTokenTypeAndExpiresAtGreaterThanAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RELATED_OBJECT), eq(TokenType.CONFIRM_EMAIL), anyLong())).thenReturn(Optional.of(token));

        Optional<TokenDto> tokenDto = tokenService.retrieveValidTokenWithRelatedObject(RELATED_OBJECT, TokenType.CONFIRM_EMAIL);

        assertThat(tokenDto).isPresent();
        assertThat(tokenDto.get().getTokenId()).isEqualTo(TOKEN_ID);
    }

    @Test
    void should_passivize_token_with_new_passive_of_reason() {
        Token token = buildToken();
        when(tokenRepository.findById(TOKEN_ID)).thenReturn(Optional.of(token));
        when(passiveService.createPassive(any(CreatePassiveVo.class))).thenReturn(PASSIVE_ID);

        tokenService.passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.EMAIL_LOGIN_TOKEN_USED);

        ArgumentCaptor<CreatePassiveVo> passiveCaptor = ArgumentCaptor.forClass(CreatePassiveVo.class);
        verify(passiveService).createPassive(passiveCaptor.capture());
        assertThat(passiveCaptor.getValue().getReasonType()).isEqualTo(PassiveReason.EMAIL_LOGIN_TOKEN_USED);
        assertThat(passiveCaptor.getValue().getResponsibleAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(token.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(tokenRepository).save(token);
    }

    @Test
    void should_passivize_token_with_existing_passive() {
        Token token = buildToken();
        when(tokenRepository.findById(TOKEN_ID)).thenReturn(Optional.of(token));

        tokenService.passivizeToken(TOKEN_ID, PASSIVE_ID);

        assertThat(token.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(tokenRepository).save(token);
        verifyNoInteractions(passiveService);
    }

    @Test
    void should_throw_not_found_when_passivized_token_does_not_exist() {
        when(tokenRepository.findById(TOKEN_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tokenService.passivizeToken(TOKEN_ID, ACCOUNT_ID, PassiveReason.USER_ACTION))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(passiveService);
        verify(tokenRepository, never()).save(any(Token.class));
    }

    @Test
    void should_shorten_token_lifespan_by_ten_minutes() {
        Token token = buildToken();
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setExpiresAt(EXPIRES_AT);
        when(tokenRepository.findById(TOKEN_ID)).thenReturn(Optional.of(token));
        when(tokenRepository.save(token)).thenReturn(token);

        tokenService.shortenTokenLifespan(tokenDto);

        assertThat(token.getExpiresAt()).isEqualTo(EXPIRES_AT - ATTEMPT_PENALTY_MILLIS);
    }

    @Test
    void should_shorten_token_lifespan_by_given_millis() {
        Token token = buildToken();
        TokenDto tokenDto = new TokenDto();
        tokenDto.setTokenId(TOKEN_ID);
        tokenDto.setExpiresAt(EXPIRES_AT);
        when(tokenRepository.findById(TOKEN_ID)).thenReturn(Optional.of(token));
        when(tokenRepository.save(token)).thenReturn(token);

        tokenService.shortenTokenLifespan(tokenDto, 1000L);

        assertThat(token.getExpiresAt()).isEqualTo(EXPIRES_AT - 1000L);
    }

    private void givenChargedTokenCount(int chargedTokenCount) {
        when(tokenRepository.chargeAttempt(eq(TOKEN_ID), eq(ATTEMPT_PENALTY_MILLIS), anyLong())).thenReturn(chargedTokenCount);
    }

    private Token buildToken() {
        Token token = new Token();
        token.setTokenId(TOKEN_ID);
        token.setRelatedObject(RELATED_OBJECT);
        token.setTokenType(TokenType.EMAIL_LOGIN);
        token.setUniqueToken(UNIQUE_TOKEN);
        token.setCommonToken(COMMON_TOKEN);
        token.setExpiresAt(EXPIRES_AT);
        return token;
    }
}
