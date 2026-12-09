package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.oauth.OauthAuthorizationCodeDto;
import co.jinear.core.model.dto.oauth.OauthAuthorizationRequestDto;
import co.jinear.core.model.entity.oauth.OauthAuthorizationCode;
import co.jinear.core.repository.oauth.OauthAuthorizationCodeRepository;
import co.jinear.core.system.util.DateHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OauthAuthorizationCodeServiceTest extends BaseTest {

    private static final String CODE_ID = "row-1";
    private static final String SECRET = "secret";
    private static final String INVALID_GRANT = "oauth.error.invalid-grant";

    @Mock
    private OauthAuthorizationCodeRepository oauthAuthorizationCodeRepository;
    @Mock
    private OauthDtoConverter oauthDtoConverter;

    private final BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder(4);
    private OauthProperties oauthProperties;
    private OauthAuthorizationCodeService oauthAuthorizationCodeService;

    @BeforeEach
    void setUp() {
        oauthProperties = new OauthProperties();
        oauthProperties.setAuthorizationCodeValiditySeconds(60);
        oauthAuthorizationCodeService = new OauthAuthorizationCodeService(
                oauthAuthorizationCodeRepository,
                oauthProperties,
                bCryptPasswordEncoder,
                oauthDtoConverter
        );
    }

    @Test
    void should_issue_a_code_that_carries_the_row_id_and_a_secret() {
        when(oauthAuthorizationCodeRepository.save(any(OauthAuthorizationCode.class))).thenAnswer(invocation -> {
            OauthAuthorizationCode saved = invocation.getArgument(0);
            saved.setOauthAuthorizationCodeId("code-row-1");
            return saved;
        });

        String code = oauthAuthorizationCodeService.issue(pendingRequest(), "account-1", "connection-1");

        assertThat(code).startsWith("code-row-1.");
        ArgumentCaptor<OauthAuthorizationCode> captor = ArgumentCaptor.forClass(OauthAuthorizationCode.class);
        verify(oauthAuthorizationCodeRepository).save(captor.capture());
        String secret = code.substring(code.indexOf('.') + 1);
        OauthAuthorizationCode saved = captor.getValue();
        assertThat(saved.getHashedCode()).doesNotContain(secret);
        assertThat(bCryptPasswordEncoder.matches(secret, saved.getHashedCode())).isTrue();
    }

    @Test
    void should_store_the_request_details_and_a_short_expiry_on_the_code() {
        when(oauthAuthorizationCodeRepository.save(any(OauthAuthorizationCode.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Date before = DateHelper.now();

        oauthAuthorizationCodeService.issue(pendingRequest(), "account-1", "connection-1");

        ArgumentCaptor<OauthAuthorizationCode> captor = ArgumentCaptor.forClass(OauthAuthorizationCode.class);
        verify(oauthAuthorizationCodeRepository).save(captor.capture());
        OauthAuthorizationCode saved = captor.getValue();
        assertThat(saved.getAccountId()).isEqualTo("account-1");
        assertThat(saved.getOauthConnectionId()).isEqualTo("connection-1");
        assertThat(saved.getClientId()).isEqualTo("https://claude.ai/client.json");
        assertThat(saved.getRedirectUri()).isEqualTo("https://claude.ai/api/mcp/auth_callback");
        assertThat(saved.getScope()).isEqualTo("tasks:read tasks:write");
        assertThat(saved.getCodeChallenge()).isEqualTo("challenge-value");
        assertThat(saved.getCodeChallengeMethod()).isEqualTo("S256");
        assertThat(saved.getResource()).isEqualTo("https://api.jinear.co/mcp");
        assertThat(saved.getConsumedAt()).isNull();
        assertThat(saved.getExpiresAt()).isAfter(before).isBeforeOrEqualTo(DateHelper.addSeconds(DateHelper.now(), 61));
    }

    @Test
    void should_redeem_a_valid_code_once() {
        OauthAuthorizationCode stored = storedCode(bCryptPasswordEncoder.encode(SECRET), null);
        OauthAuthorizationCodeDto codeDto = new OauthAuthorizationCodeDto();
        codeDto.setOauthAuthorizationCodeId(CODE_ID);
        when(oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(CODE_ID)).thenReturn(Optional.of(stored));
        when(oauthDtoConverter.convert(stored)).thenReturn(codeDto);

        OauthAuthorizationCodeDto redeemed = oauthAuthorizationCodeService.redeem(CODE_ID + "." + SECRET);

        assertThat(redeemed).isSameAs(codeDto);
        assertThat(stored.getConsumedAt()).isNotNull();
        verify(oauthAuthorizationCodeRepository).save(stored);
    }

    @Test
    void should_split_the_presented_code_at_the_first_separator_only() {
        String secretWithSeparator = "sec.ret";
        OauthAuthorizationCode stored = storedCode(bCryptPasswordEncoder.encode(secretWithSeparator), null);
        when(oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(CODE_ID)).thenReturn(Optional.of(stored));

        oauthAuthorizationCodeService.redeem(CODE_ID + "." + secretWithSeparator);

        assertThat(stored.getConsumedAt()).isNotNull();
    }

    @Test
    void should_refuse_a_replayed_code() {
        OauthAuthorizationCode stored = storedCode(bCryptPasswordEncoder.encode(SECRET), DateHelper.now());
        when(oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(CODE_ID)).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> oauthAuthorizationCodeService.redeem(CODE_ID + "." + SECRET))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthAuthorizationCodeRepository, never()).save(any(OauthAuthorizationCode.class));
    }

    @Test
    void should_refuse_a_wrong_secret_even_with_the_right_row_id() {
        OauthAuthorizationCode stored = storedCode(bCryptPasswordEncoder.encode(SECRET), null);
        when(oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(CODE_ID)).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> oauthAuthorizationCodeService.redeem(CODE_ID + ".wrong"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        assertThat(stored.getConsumedAt()).isNull();
        verify(oauthAuthorizationCodeRepository, never()).save(any(OauthAuthorizationCode.class));
    }

    @Test
    void should_refuse_an_expired_code() {
        OauthAuthorizationCode stored = storedCode(bCryptPasswordEncoder.encode(SECRET), null);
        stored.setExpiresAt(DateHelper.substractSeconds(DateHelper.now(), 5));
        when(oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull(CODE_ID)).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> oauthAuthorizationCodeService.redeem(CODE_ID + "." + SECRET))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        verify(oauthAuthorizationCodeRepository, never()).save(any(OauthAuthorizationCode.class));
    }

    @Test
    void should_refuse_an_unknown_code() {
        when(oauthAuthorizationCodeRepository.findByOauthAuthorizationCodeIdAndPassiveIdIsNull("row-9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> oauthAuthorizationCodeService.redeem("row-9." + SECRET))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_refuse_a_malformed_code() {
        assertThatThrownBy(() -> oauthAuthorizationCodeService.redeem("no-separator"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
        assertThatThrownBy(() -> oauthAuthorizationCodeService.redeem(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_GRANT);
    }

    @Test
    void should_purge_the_codes_that_expired_before_the_cutoff() {
        Date cutoff = DateHelper.now();
        when(oauthAuthorizationCodeRepository.deleteAllExpiredBefore(cutoff)).thenReturn(3);

        int purged = oauthAuthorizationCodeService.purgeExpiredBefore(cutoff);

        assertThat(purged).isEqualTo(3);
    }

    private OauthAuthorizationRequestDto pendingRequest() {
        OauthAuthorizationRequestDto request = new OauthAuthorizationRequestDto();
        request.setClientId("https://claude.ai/client.json");
        request.setRedirectUri("https://claude.ai/api/mcp/auth_callback");
        request.setScope("tasks:read tasks:write");
        request.setCodeChallenge("challenge-value");
        request.setCodeChallengeMethod("S256");
        request.setResource("https://api.jinear.co/mcp");
        return request;
    }

    private OauthAuthorizationCode storedCode(String hashedCode, Date consumedAt) {
        OauthAuthorizationCode code = new OauthAuthorizationCode();
        code.setOauthAuthorizationCodeId(CODE_ID);
        code.setHashedCode(hashedCode);
        code.setAccountId("account-1");
        code.setClientId("https://claude.ai/client.json");
        code.setOauthConnectionId("connection-1");
        code.setRedirectUri("https://claude.ai/api/mcp/auth_callback");
        code.setScope("tasks:read");
        code.setCodeChallenge("challenge-value");
        code.setCodeChallengeMethod("S256");
        code.setExpiresAt(DateHelper.addSeconds(DateHelper.now(), 60));
        code.setConsumedAt(consumedAt);
        return code;
    }
}
