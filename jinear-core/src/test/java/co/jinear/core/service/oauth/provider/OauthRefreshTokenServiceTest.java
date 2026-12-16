package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthRefreshTokenDto;
import co.jinear.core.model.entity.oauth.OauthRefreshToken;
import co.jinear.core.repository.oauth.OauthRefreshTokenRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OauthRefreshTokenServiceTest extends BaseTest {

    private static final String TOKEN_ID = "row-1";
    private static final String SECRET = "secret";
    private static final String CONNECTION_ID = "connection-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String INVALID_GRANT = "oauth.error.invalid-grant";

    @Mock
    private OauthRefreshTokenRepository oauthRefreshTokenRepository;
    @Mock
    private OauthConnectionService oauthConnectionService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private OauthDtoConverter oauthDtoConverter;

    private final BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder(4);
    private OauthRefreshTokenService oauthRefreshTokenService;

    @BeforeEach
    void setUp() {
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setRefreshTokenValidityDays(30);
        oauthRefreshTokenService = new OauthRefreshTokenService(
                oauthRefreshTokenRepository,
                oauthConnectionService,
                oauthProperties,
                bCryptPasswordEncoder,
                passiveService,
                oauthDtoConverter
        );
    }

    @Test
    void should_issue_a_token_carrying_the_row_id_and_a_secret() {
        when(oauthRefreshTokenRepository.save(any(OauthRefreshToken.class))).thenAnswer(invocation -> {
            OauthRefreshToken saved = invocation.getArgument(0);
            saved.setOauthRefreshTokenId("token-row-1");
            return saved;
        });

        String token = oauthRefreshTokenService.issue(CONNECTION_ID);

        assertThat(token).startsWith("token-row-1.");
        ArgumentCaptor<OauthRefreshToken> captor = ArgumentCaptor.forClass(OauthRefreshToken.class);
        verify(oauthRefreshTokenRepository).save(captor.capture());
        OauthRefreshToken saved = captor.getValue();
        String secret = token.substring(token.indexOf('.') + 1);
        assertThat(saved.getOauthConnectionId()).isEqualTo(CONNECTION_ID);
        assertThat(bCryptPasswordEncoder.matches(secret, saved.getHashedToken())).isTrue();
        assertThat(saved.getExpiresAt()).isAfter(DateHelper.addDays(DateHelper.now(), 29));
        assertThat(saved.getConsumedAt()).isNull();
    }

    @Test
    void should_redeem_a_live_token() {
        OauthRefreshToken stored = storedToken(bCryptPasswordEncoder.encode(SECRET), null);
        OauthRefreshTokenDto tokenDto = new OauthRefreshTokenDto();
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(stored));
        when(oauthDtoConverter.convert(stored)).thenReturn(tokenDto);

        OauthRefreshTokenDto redeemed = oauthRefreshTokenService.redeem(TOKEN_ID + "." + SECRET);

        assertThat(redeemed).isSameAs(tokenDto);
        verify(oauthRefreshTokenRepository, never()).save(any(OauthRefreshToken.class));
    }

    @Test
    void should_mark_the_old_token_spent_and_point_it_at_its_successor_on_rotation() {
        OauthRefreshToken current = storedToken(bCryptPasswordEncoder.encode(SECRET), null);
        when(oauthRefreshTokenRepository.save(any(OauthRefreshToken.class))).thenAnswer(invocation -> {
            OauthRefreshToken saved = invocation.getArgument(0);
            if (saved.getOauthRefreshTokenId() == null) {
                saved.setOauthRefreshTokenId("row-2");
            }
            return saved;
        });
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(current));

        String replacement = oauthRefreshTokenService.rotate(TOKEN_ID);

        assertThat(replacement).startsWith("row-2.");
        assertThat(current.getConsumedAt()).isNotNull();
        assertThat(current.getRotatedTo()).isEqualTo("row-2");
    }

    @Test
    void should_refuse_rotating_an_unknown_token() {
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull("row-9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthRefreshTokenService.rotate("row-9"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_revoke_the_whole_connection_when_a_spent_token_is_reused() {
        OauthRefreshToken spent = storedToken(bCryptPasswordEncoder.encode(SECRET), DateHelper.now());
        spent.setRotatedTo("row-2");
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(spent));
        when(oauthRefreshTokenRepository.findAllByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(List.of(spent));
        when(passiveService.createSystemActionPassive()).thenReturn(PASSIVE_ID);

        assertThatThrownBy(() -> oauthRefreshTokenService.redeem(TOKEN_ID + "." + SECRET))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);

        verify(oauthConnectionService).revoke(CONNECTION_ID);
        verify(oauthRefreshTokenRepository).saveAll(List.of(spent));
        assertThat(spent.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_refuse_a_wrong_secret_without_revoking_anything() {
        OauthRefreshToken stored = storedToken(bCryptPasswordEncoder.encode(SECRET), null);
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> oauthRefreshTokenService.redeem(TOKEN_ID + ".wrong"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthConnectionService, never()).revoke(anyString());
    }

    @Test
    void should_not_revoke_the_connection_when_a_spent_token_is_presented_with_a_wrong_secret() {
        OauthRefreshToken spent = storedToken(bCryptPasswordEncoder.encode(SECRET), DateHelper.now());
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(spent));

        assertThatThrownBy(() -> oauthRefreshTokenService.redeem(TOKEN_ID + ".wrong"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthConnectionService, never()).revoke(anyString());
    }

    @Test
    void should_refuse_an_expired_token() {
        OauthRefreshToken stored = storedToken(bCryptPasswordEncoder.encode(SECRET), null);
        stored.setExpiresAt(DateHelper.substractDays(DateHelper.now(), 1));
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> oauthRefreshTokenService.redeem(TOKEN_ID + "." + SECRET))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_refuse_an_unknown_token() {
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull("row-9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthRefreshTokenService.redeem("row-9." + SECRET))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_refuse_a_malformed_token() {
        assertThatThrownBy(() -> oauthRefreshTokenService.redeem("no-separator"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        assertThatThrownBy(() -> oauthRefreshTokenService.redeem(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_revoke_the_connection_and_all_its_tokens_by_a_live_token() {
        OauthRefreshToken stored = storedToken(bCryptPasswordEncoder.encode(SECRET), null);
        OauthRefreshTokenDto tokenDto = new OauthRefreshTokenDto();
        tokenDto.setOauthConnectionId(CONNECTION_ID);
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull(TOKEN_ID)).thenReturn(Optional.of(stored));
        when(oauthDtoConverter.convert(stored)).thenReturn(tokenDto);
        when(oauthRefreshTokenRepository.findAllByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(List.of(stored));
        when(passiveService.createSystemActionPassive()).thenReturn(PASSIVE_ID);

        oauthRefreshTokenService.revokeConnectionByToken(TOKEN_ID + "." + SECRET);

        verify(oauthConnectionService).revoke(CONNECTION_ID);
        assertThat(stored.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_answer_quietly_when_revoking_by_an_unusable_token() {
        when(oauthRefreshTokenRepository.findByOauthRefreshTokenIdAndPassiveIdIsNull("row-9")).thenReturn(Optional.empty());

        oauthRefreshTokenService.revokeConnectionByToken("row-9." + SECRET);

        verify(oauthConnectionService, never()).revoke(anyString());
    }

    @Test
    void should_do_nothing_when_revoking_by_a_missing_or_blank_token() {
        oauthRefreshTokenService.revokeConnectionByToken(null);
        oauthRefreshTokenService.revokeConnectionByToken("  ");

        verifyNoInteractions(oauthRefreshTokenRepository);
        verifyNoInteractions(oauthConnectionService);
    }

    @Test
    void should_not_create_a_passive_record_when_the_connection_has_no_live_tokens() {
        when(oauthRefreshTokenRepository.findAllByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(List.of());

        oauthRefreshTokenService.revokeAllForConnection(CONNECTION_ID);

        verifyNoInteractions(passiveService);
        verify(oauthRefreshTokenRepository, never()).saveAll(any());
    }

    @Test
    void should_stamp_every_live_token_of_the_connection_with_one_passive_record() {
        OauthRefreshToken first = storedToken("hash-1", null);
        OauthRefreshToken second = storedToken("hash-2", null);
        when(oauthRefreshTokenRepository.findAllByOauthConnectionIdAndPassiveIdIsNull(CONNECTION_ID)).thenReturn(List.of(first, second));
        when(passiveService.createSystemActionPassive()).thenReturn(PASSIVE_ID);

        oauthRefreshTokenService.revokeAllForConnection(CONNECTION_ID);

        assertThat(first.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(second.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(oauthRefreshTokenRepository).saveAll(List.of(first, second));
    }

    private OauthRefreshToken storedToken(String hashedToken, Date consumedAt) {
        OauthRefreshToken token = new OauthRefreshToken();
        token.setOauthRefreshTokenId(TOKEN_ID);
        token.setHashedToken(hashedToken);
        token.setOauthConnectionId(CONNECTION_ID);
        token.setExpiresAt(DateHelper.addDays(DateHelper.now(), 30));
        token.setConsumedAt(consumedAt);
        return token;
    }
}
