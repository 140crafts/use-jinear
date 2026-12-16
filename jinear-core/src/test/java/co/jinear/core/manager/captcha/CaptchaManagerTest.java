package co.jinear.core.manager.captcha;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.captcha.CaptchaChallengeDto;
import co.jinear.core.model.response.captcha.CaptchaChallengeResponse;
import co.jinear.core.service.captcha.CaptchaChallengeService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CaptchaManagerTest extends BaseTest {

    @Mock
    private CaptchaChallengeService captchaChallengeService;
    @Mock
    private HttpServletRequest httpServletRequest;

    private CaptchaManager captchaManager;

    @BeforeEach
    void setUp() {
        captchaManager = new CaptchaManager(
                captchaChallengeService
        );
    }

    @Test
    void should_generate_captcha_challenge_for_request() {
        CaptchaChallengeDto captchaChallengeDto = new CaptchaChallengeDto();
        captchaChallengeDto.setDifficulty(4);
        when(captchaChallengeService.initialize(httpServletRequest)).thenReturn(captchaChallengeDto);

        CaptchaChallengeResponse response = captchaManager.generate(httpServletRequest);

        assertThat(response.getCaptchaChallengeDto()).isSameAs(captchaChallengeDto);
    }
}
