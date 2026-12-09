package co.jinear.core.converter.google;

import co.jinear.core.config.properties.GCloudProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.google.UserConsentPurposeType;
import co.jinear.core.model.vo.google.GetAuthTokenVo;
import co.jinear.core.model.vo.google.GetRefreshTokenVo;
import co.jinear.core.system.gcloud.auth.model.enumtype.AccessType;
import co.jinear.core.system.gcloud.auth.model.enumtype.GrantType;
import co.jinear.core.system.gcloud.auth.model.request.GoogleAuthTokenRequest;
import co.jinear.core.system.gcloud.auth.model.request.GoogleRefreshTokenRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GoogleTokenVoConverterTest extends BaseTest {

    private static final String CLIENT_ID = "jinear-client-id";
    private static final String CLIENT_SECRET = "jinear-client-secret";
    private static final String LOGIN_REDIRECT_URL = "https://jinear.test/login-callback";
    private static final String ATTACH_MAIL_REDIRECT_URL = "https://jinear.test/mail-callback";
    private static final String ATTACH_CALENDAR_REDIRECT_URL = "https://jinear.test/calendar-callback";
    private static final String CODE = "google-code";
    private static final String REFRESH_TOKEN = "refresh-token";

    private GoogleTokenVoConverter googleTokenVoConverter;

    @BeforeEach
    void setUp() {
        GCloudProperties gCloudProperties = new GCloudProperties();
        gCloudProperties.setOauthClientId(CLIENT_ID);
        gCloudProperties.setOauthClientSecret(CLIENT_SECRET);
        gCloudProperties.setLoginRedirectUrl(LOGIN_REDIRECT_URL);
        gCloudProperties.setAttachMailRedirectUrl(ATTACH_MAIL_REDIRECT_URL);
        gCloudProperties.setAttachCalendarRedirectUrl(ATTACH_CALENDAR_REDIRECT_URL);
        googleTokenVoConverter = new GoogleTokenVoConverter(gCloudProperties);
    }

    @Test
    void should_build_authorization_code_request_for_login() {
        GetAuthTokenVo vo = buildAuthTokenVo(UserConsentPurposeType.LOGIN);

        GoogleAuthTokenRequest request = googleTokenVoConverter.convert(vo);

        assertThat(request.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(request.getClientSecret()).isEqualTo(CLIENT_SECRET);
        assertThat(request.getCode()).isEqualTo(CODE);
        assertThat(request.getRedirectUri()).isEqualTo(LOGIN_REDIRECT_URL);
        assertThat(request.getGrantType()).isEqualTo(GrantType.AUTHORIZATION_CODE);
        assertThat(request.getAccessType()).isEqualTo(AccessType.OFFLINE);
    }

    @Test
    void should_use_attach_mail_redirect_url_for_attach_mail() {
        GetAuthTokenVo vo = buildAuthTokenVo(UserConsentPurposeType.ATTACH_MAIL);

        GoogleAuthTokenRequest request = googleTokenVoConverter.convert(vo);

        assertThat(request.getRedirectUri()).isEqualTo(ATTACH_MAIL_REDIRECT_URL);
    }

    @Test
    void should_use_attach_calendar_redirect_url_for_attach_calendar() {
        GetAuthTokenVo vo = buildAuthTokenVo(UserConsentPurposeType.ATTACH_CALENDAR);

        GoogleAuthTokenRequest request = googleTokenVoConverter.convert(vo);

        assertThat(request.getRedirectUri()).isEqualTo(ATTACH_CALENDAR_REDIRECT_URL);
    }

    @Test
    void should_build_refresh_token_request() {
        GetRefreshTokenVo vo = new GetRefreshTokenVo();
        vo.setRefreshToken(REFRESH_TOKEN);

        GoogleRefreshTokenRequest request = googleTokenVoConverter.convert(vo);

        assertThat(request.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(request.getClientSecret()).isEqualTo(CLIENT_SECRET);
        assertThat(request.getRefreshToken()).isEqualTo(REFRESH_TOKEN);
        assertThat(request.getGrantType()).isEqualTo(GrantType.REFRESH_TOKEN);
    }

    private GetAuthTokenVo buildAuthTokenVo(UserConsentPurposeType purposeType) {
        GetAuthTokenVo vo = new GetAuthTokenVo();
        vo.setCode(CODE);
        vo.setUserConsentPurposeType(purposeType);
        return vo;
    }
}
