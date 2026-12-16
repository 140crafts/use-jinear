package co.jinear.core.converter.google;

import co.jinear.core.config.properties.GCloudProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.google.UserConsentPurposeType;
import co.jinear.core.model.vo.google.GenerateUserConsentUrlVo;
import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URIBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class GenerateUserConsentUrlVoToUrlConverterTest extends BaseTest {

    private static final String CLIENT_ID = "jinear-client-id";
    private static final String LOGIN_REDIRECT_URL = "https://jinear.test/login-callback";
    private static final String ATTACH_MAIL_REDIRECT_URL = "https://jinear.test/mail-callback";
    private static final String ATTACH_CALENDAR_REDIRECT_URL = "https://jinear.test/calendar-callback";
    private static final String STATE = "{\"workspaceId\":\"workspace-id\"}";
    private static final String CALENDAR_SCOPE = "https://www.googleapis.com/auth/calendar";

    private GenerateUserConsentUrlVoToUrlConverter generateUserConsentUrlVoToUrlConverter;

    @BeforeEach
    void setUp() {
        GCloudProperties gCloudProperties = new GCloudProperties();
        gCloudProperties.setOauthClientId(CLIENT_ID);
        gCloudProperties.setLoginRedirectUrl(LOGIN_REDIRECT_URL);
        gCloudProperties.setAttachMailRedirectUrl(ATTACH_MAIL_REDIRECT_URL);
        gCloudProperties.setAttachCalendarRedirectUrl(ATTACH_CALENDAR_REDIRECT_URL);
        generateUserConsentUrlVoToUrlConverter = new GenerateUserConsentUrlVoToUrlConverter(gCloudProperties);
    }

    @Test
    void should_build_google_consent_url_with_client_and_flow_parameters() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.LOGIN);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        Map<String, String> parameters = parse(url);
        assertThat(url).startsWith("https://accounts.google.com/o/oauth2/auth?");
        assertThat(parameters.get("client_id")).isEqualTo(CLIENT_ID);
        assertThat(parameters.get("response_type")).isEqualTo("code");
        assertThat(parameters.get("access_type")).isEqualTo("offline");
        assertThat(parameters.get("include_granted_scopes")).isEqualTo("true");
        assertThat(parameters.get("state")).isEqualTo(STATE);
    }

    @Test
    void should_use_login_redirect_url_for_login_purpose() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.LOGIN);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        assertThat(parse(url).get("redirect_uri")).isEqualTo(LOGIN_REDIRECT_URL);
    }

    @Test
    void should_use_attach_mail_redirect_url_for_attach_mail_purpose() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.ATTACH_MAIL);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        assertThat(parse(url).get("redirect_uri")).isEqualTo(ATTACH_MAIL_REDIRECT_URL);
    }

    @Test
    void should_use_attach_calendar_redirect_url_for_attach_calendar_purpose() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.ATTACH_CALENDAR);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        assertThat(parse(url).get("redirect_uri")).isEqualTo(ATTACH_CALENDAR_REDIRECT_URL);
    }

    @Test
    void should_request_only_basic_scopes_when_no_extra_scopes_are_included() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.LOGIN);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        List<String> scopes = List.of(parse(url).get("scope").split(" "));
        assertThat(scopes).containsExactly("openid", "profile", "email");
    }

    @Test
    void should_add_calendar_scopes_after_basic_scopes_when_calendar_scopes_are_included() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.ATTACH_CALENDAR);
        vo.setIncludeCalendarScopes(Boolean.TRUE);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        List<String> scopes = List.of(parse(url).get("scope").split(" "));
        assertThat(scopes).startsWith("openid", "profile", "email", CALENDAR_SCOPE);
        assertThat(scopes).hasSize(6);
    }

    @Test
    void should_not_add_calendar_scopes_when_the_flag_is_null() throws URISyntaxException {
        GenerateUserConsentUrlVo vo = buildVo(UserConsentPurposeType.LOGIN);
        vo.setIncludeCalendarScopes(null);
        vo.setIncludeEmailScopes(null);

        String url = generateUserConsentUrlVoToUrlConverter.convert(vo);

        List<String> scopes = List.of(parse(url).get("scope").split(" "));
        assertThat(scopes).hasSize(3);
    }

    private GenerateUserConsentUrlVo buildVo(UserConsentPurposeType purposeType) {
        GenerateUserConsentUrlVo vo = new GenerateUserConsentUrlVo();
        vo.setUserConsentPurposeType(purposeType);
        vo.setState(STATE);
        return vo;
    }

    private Map<String, String> parse(String url) throws URISyntaxException {
        URI uri = new URI(url);
        URIBuilder uriBuilder = new URIBuilder(uri);
        return uriBuilder.getQueryParams()
                .stream()
                .collect(Collectors.toMap(NameValuePair::getName, NameValuePair::getValue));
    }
}
