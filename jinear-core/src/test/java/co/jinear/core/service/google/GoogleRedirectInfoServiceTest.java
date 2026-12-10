package co.jinear.core.service.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.google.GenerateUserConsentUrlVoToUrlConverter;
import co.jinear.core.model.enumtype.google.UserConsentPurposeType;
import co.jinear.core.model.vo.google.AttachAccountStateParameters;
import co.jinear.core.model.vo.google.GenerateUserConsentUrlVo;
import com.google.gson.Gson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GoogleRedirectInfoServiceTest extends BaseTest {

    private static final String CONSENT_URL = "https://accounts.google.com/o/oauth2/auth?client_id=jinear";
    private static final String CSRF = "mobile-csrf";
    private static final String WORKSPACE_ID = "workspace-id";
    private static final String STATE_TOKEN = "state-token";

    @Mock
    private GenerateUserConsentUrlVoToUrlConverter generateUserConsentUrlVoToUrlConverter;

    private Gson gson;
    private GoogleRedirectInfoService googleRedirectInfoService;

    @BeforeEach
    void setUp() {
        gson = new Gson();
        googleRedirectInfoService = new GoogleRedirectInfoService(generateUserConsentUrlVoToUrlConverter, gson);
        when(generateUserConsentUrlVoToUrlConverter.convert(any(GenerateUserConsentUrlVo.class))).thenReturn(CONSENT_URL);
    }

    @Test
    void should_build_login_url_with_basic_scopes_and_the_state_token() {
        String url = googleRedirectInfoService.retrieveLoginUrl(STATE_TOKEN);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = captureVo();
        AttachAccountStateParameters state = gson.fromJson(generateUserConsentUrlVo.getState(), AttachAccountStateParameters.class);
        assertThat(url).isEqualTo(CONSENT_URL);
        assertThat(generateUserConsentUrlVo.getUserConsentPurposeType()).isEqualTo(UserConsentPurposeType.LOGIN);
        assertThat(generateUserConsentUrlVo.getIncludeEmailScopes()).isFalse();
        assertThat(generateUserConsentUrlVo.getIncludeCalendarScopes()).isFalse();
        assertThat(state.getStateToken()).isEqualTo(STATE_TOKEN);
        assertThat(state.getAppLogin()).isFalse();
        assertThat(state.getWorkspaceId()).isNull();
    }

    @Test
    void should_build_mobile_login_url_with_app_login_state_and_csrf() {
        String url = googleRedirectInfoService.retrieveMobileLoginUrl(CSRF);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = captureVo();
        AttachAccountStateParameters state = gson.fromJson(generateUserConsentUrlVo.getState(), AttachAccountStateParameters.class);
        assertThat(url).isEqualTo(CONSENT_URL);
        assertThat(generateUserConsentUrlVo.getUserConsentPurposeType()).isEqualTo(UserConsentPurposeType.LOGIN);
        assertThat(generateUserConsentUrlVo.getIncludeCalendarScopes()).isFalse();
        assertThat(state.getAppLogin()).isTrue();
        assertThat(state.getCsrf()).isEqualTo(CSRF);
        assertThat(state.getWorkspaceId()).isNull();
        assertThat(state.getStateToken()).isNull();
    }

    @Test
    void should_build_attach_mail_url_with_workspace_state_and_all_scopes() {
        String url = googleRedirectInfoService.retrieveAttachMailUrl(WORKSPACE_ID, STATE_TOKEN);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = captureVo();
        AttachAccountStateParameters state = gson.fromJson(generateUserConsentUrlVo.getState(), AttachAccountStateParameters.class);
        assertThat(url).isEqualTo(CONSENT_URL);
        assertThat(generateUserConsentUrlVo.getUserConsentPurposeType()).isEqualTo(UserConsentPurposeType.ATTACH_MAIL);
        assertThat(generateUserConsentUrlVo.getIncludeEmailScopes()).isTrue();
        assertThat(generateUserConsentUrlVo.getIncludeCalendarScopes()).isTrue();
        assertThat(state.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(state.getStateToken()).isEqualTo(STATE_TOKEN);
        assertThat(state.getAppLogin()).isFalse();
    }

    @Test
    void should_build_attach_calendar_url_with_workspace_state_and_all_scopes() {
        String url = googleRedirectInfoService.retrieveAttachCalendarUrl(WORKSPACE_ID, STATE_TOKEN);

        GenerateUserConsentUrlVo generateUserConsentUrlVo = captureVo();
        AttachAccountStateParameters state = gson.fromJson(generateUserConsentUrlVo.getState(), AttachAccountStateParameters.class);
        assertThat(url).isEqualTo(CONSENT_URL);
        assertThat(generateUserConsentUrlVo.getUserConsentPurposeType()).isEqualTo(UserConsentPurposeType.ATTACH_CALENDAR);
        assertThat(generateUserConsentUrlVo.getIncludeEmailScopes()).isTrue();
        assertThat(generateUserConsentUrlVo.getIncludeCalendarScopes()).isTrue();
        assertThat(state.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(state.getStateToken()).isEqualTo(STATE_TOKEN);
    }

    private GenerateUserConsentUrlVo captureVo() {
        ArgumentCaptor<GenerateUserConsentUrlVo> captor = ArgumentCaptor.forClass(GenerateUserConsentUrlVo.class);
        verify(generateUserConsentUrlVoToUrlConverter).convert(captor.capture());
        return captor.getValue();
    }
}
