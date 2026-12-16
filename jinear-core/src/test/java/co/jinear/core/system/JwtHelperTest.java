package co.jinear.core.system;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.vo.auth.AuthResponseVo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Offset.offset;

class JwtHelperTest extends BaseTest {

    private static final String SECRET = "unit-test-session-secret";
    private static final String MESSAGING_SECRET = "unit-test-messaging-secret";
    private static final String OTHER_SECRET = "another-secret";
    private static final String ACCOUNT_ID = "account-1";
    private static final String ROBOT_ID = "robot-1";
    private static final String SESSION_INFO_ID = "session-info-1";
    private static final List<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN"));

    private JwtHelper jwtHelper;

    @BeforeEach
    void setUp() {
        jwtHelper = new JwtHelper();
        ReflectionTestUtils.setField(jwtHelper, "secret", SECRET);
        ReflectionTestUtils.setField(jwtHelper, "messagingSecret", MESSAGING_SECRET);
    }

    @Test
    void should_generate_session_token_with_subject_authorities_session_and_locale() {
        AuthResponseVo authResponseVo = new AuthResponseVo(ACCOUNT_ID, LocaleType.TR, AUTHORITIES);

        String token = jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID);

        assertThat(jwtHelper.getSubjectFromToken(token)).isEqualTo(ACCOUNT_ID);
        assertThat(jwtHelper.getGrantedAuthorities(token)).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER", "ROLE_ADMIN");
        assertThat(jwtHelper.getSessionIdFromToken(token)).isEqualTo(SESSION_INFO_ID);
        assertThat(jwtHelper.getLocaleFromToken(token)).isEqualTo(LocaleType.TR);
        assertThat(jwtHelper.validateToken(token)).isTrue();
        assertThat(jwtHelper.isRobot(token)).isFalse();
    }

    @Test
    void should_expire_session_token_after_one_hundred_eighty_days() {
        AuthResponseVo authResponseVo = new AuthResponseVo(ACCOUNT_ID, LocaleType.EN, AUTHORITIES);
        long expectedExpiration = System.currentTimeMillis() + Duration.ofDays(JwtHelper.JWT_TOKEN_VALIDITY).toMillis();

        String token = jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID);

        Date expiration = jwtHelper.getExpirationDateFromToken(token);
        assertThat(expiration.getTime()).isCloseTo(expectedExpiration, offset(Duration.ofMinutes(1).toMillis()));
    }

    @Test
    void should_return_no_locale_when_token_has_no_locale() {
        AuthResponseVo authResponseVo = new AuthResponseVo(ACCOUNT_ID, null, AUTHORITIES);

        String token = jwtHelper.generateToken(authResponseVo, SESSION_INFO_ID);

        assertThat(jwtHelper.getLocaleFromToken(token)).isNull();
    }

    @Test
    void should_reject_token_signed_with_another_secret() {
        String token = Jwts.builder()
                .setSubject(ACCOUNT_ID)
                .setExpiration(new Date(System.currentTimeMillis() + Duration.ofHours(1).toMillis()))
                .signWith(SignatureAlgorithm.HS512, OTHER_SECRET.getBytes(StandardCharsets.UTF_8))
                .compact();

        assertThatThrownBy(() -> jwtHelper.getSubjectFromToken(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void should_generate_robot_token_with_robot_role_and_flag() {
        String token = jwtHelper.generateRobotToken(ROBOT_ID);

        assertThat(jwtHelper.getSubjectFromToken(token)).isEqualTo(ROBOT_ID);
        assertThat(jwtHelper.isRobot(token)).isTrue();
        assertThat(jwtHelper.getGrantedAuthorities(token)).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ROBOT");
    }

    @Test
    void should_sign_messaging_token_with_messaging_secret_for_two_minutes() {
        long expectedExpiration = System.currentTimeMillis() + Duration.ofSeconds(JwtHelper.MESSAGING_JWT_TOKEN_VALIDITY_IN_SECONDS).toMillis();

        String token = jwtHelper.generateMessagingToken(ACCOUNT_ID);

        Claims claims = Jwts.parser()
                .setSigningKey(MESSAGING_SECRET.getBytes(StandardCharsets.UTF_8))
                .parseClaimsJws(token)
                .getBody();
        assertThat(claims.getSubject()).isEqualTo(ACCOUNT_ID);
        assertThat(claims.getExpiration().getTime()).isCloseTo(expectedExpiration, offset(Duration.ofSeconds(5).toMillis()));
        assertThatThrownBy(() -> jwtHelper.getSubjectFromToken(token))
                .isInstanceOf(SignatureException.class);
    }
}
