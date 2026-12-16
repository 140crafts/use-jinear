package co.jinear.core.service.captcha;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.captcha.CaptchaChallengeDto;
import co.jinear.core.model.vo.captcha.CaptchaResolveVo;
import co.jinear.core.repository.captcha.CaptchaRepository;
import co.jinear.ratelimiter.resolver.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CaptchaChallengeServiceTest extends BaseTest {

    private static final String CLIENT_IP = "203.0.113.7";
    private static final String FIRST_PREFIX = "a1b2c3d4e5";
    private static final String SECOND_PREFIX = "f6a7b8c9d0";
    private static final String PREFIX_PATTERN = "[0-9a-f]{10}";
    private static final int SOLVABLE_DIFFICULTY = 1;

    @Mock
    private CaptchaRepository captchaRepository;
    @Mock
    private ClientIpResolver clientIpResolver;
    @Mock
    private HttpServletRequest httpServletRequest;

    private CaptchaChallengeService captchaChallengeService;

    @BeforeEach
    void setUp() {
        captchaChallengeService = new CaptchaChallengeService(
                captchaRepository,
                clientIpResolver
        );
    }

    @ParameterizedTest
    @CsvSource({"0,4", "4,4", "5,5", "14,5", "15,6", "29,6", "30,50", "1000,50"})
    void should_raise_difficulty_with_request_count_in_window(int requestCount, int expectedDifficulty) {
        when(captchaRepository.incrementAndGetRequestCount(CLIENT_IP)).thenReturn(requestCount);

        CaptchaChallengeDto captchaChallengeDto = captchaChallengeService.initialize(CLIENT_IP);

        assertThat(captchaChallengeDto.getDifficulty()).isEqualTo(expectedDifficulty);
    }

    @Test
    void should_store_challenge_with_two_hex_prefixes_for_client_ip() {
        when(clientIpResolver.resolveClientIp(httpServletRequest)).thenReturn(CLIENT_IP);
        when(captchaRepository.incrementAndGetRequestCount(CLIENT_IP)).thenReturn(0);

        CaptchaChallengeDto captchaChallengeDto = captchaChallengeService.initialize(httpServletRequest);

        assertThat(captchaChallengeDto.getPrefixes()).hasSize(2).allMatch(prefix -> prefix.matches(PREFIX_PATTERN));
        assertThat(captchaChallengeDto.getPrefixes()[0]).isNotEqualTo(captchaChallengeDto.getPrefixes()[1]);
        verify(captchaRepository).storeChallenge(CLIENT_IP, captchaChallengeDto);
    }

    @Test
    void should_accept_solution_when_every_hash_has_required_leading_zeros() {
        givenStoredChallenge();
        List<CaptchaResolveVo> resolveVos = List.of(
                new CaptchaResolveVo(FIRST_PREFIX, findNonce(FIRST_PREFIX, true)),
                new CaptchaResolveVo(SECOND_PREFIX, findNonce(SECOND_PREFIX, true))
        );

        boolean verified = captchaChallengeService.verifySolution(httpServletRequest, resolveVos);

        assertThat(verified).isTrue();
        verify(captchaRepository).getChallenge(CLIENT_IP, FIRST_PREFIX + SECOND_PREFIX);
    }

    @Test
    void should_reject_solution_when_one_hash_misses_required_leading_zeros() {
        givenStoredChallenge();
        List<CaptchaResolveVo> resolveVos = List.of(
                new CaptchaResolveVo(FIRST_PREFIX, findNonce(FIRST_PREFIX, true)),
                new CaptchaResolveVo(SECOND_PREFIX, findNonce(SECOND_PREFIX, false))
        );

        boolean verified = captchaChallengeService.verifySolution(httpServletRequest, resolveVos);

        assertThat(verified).isFalse();
    }

    @Test
    void should_throw_not_valid_when_solution_is_missing() {
        assertThatThrownBy(() -> captchaChallengeService.verifySolution(httpServletRequest, null))
                .isInstanceOf(NotValidException.class);
        assertThatThrownBy(() -> captchaChallengeService.verifySolution(httpServletRequest, List.of()))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(clientIpResolver, captchaRepository);
    }

    private void givenStoredChallenge() {
        CaptchaChallengeDto captchaChallengeDto = new CaptchaChallengeDto();
        captchaChallengeDto.setPrefixes(new String[]{FIRST_PREFIX, SECOND_PREFIX});
        captchaChallengeDto.setDifficulty(SOLVABLE_DIFFICULTY);
        when(clientIpResolver.resolveClientIp(any(HttpServletRequest.class))).thenReturn(CLIENT_IP);
        when(captchaRepository.getChallenge(CLIENT_IP, FIRST_PREFIX + SECOND_PREFIX)).thenReturn(captchaChallengeDto);
    }

    private long findNonce(String prefix, boolean solving) {
        return LongStream.iterate(0L, nonce -> nonce + 1)
                .filter(nonce -> sha256Hex(prefix + nonce).startsWith("0") == solving)
                .findFirst()
                .orElseThrow();
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] hash = messageDigest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
