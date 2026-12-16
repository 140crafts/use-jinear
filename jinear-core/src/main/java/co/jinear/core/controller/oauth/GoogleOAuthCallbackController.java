package co.jinear.core.controller.oauth;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.manager.oauth.GoogleOAuthCallbackManager;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

import static co.jinear.core.manager.auth.AuthCookieManager.GOOGLE_OAUTH_STATE_COOKIE;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/oauth/google/callback")
public class GoogleOAuthCallbackController {

    private final FeProperties feProperties;
    private final GoogleOAuthCallbackManager googleOAuthCallbackManager;

    @Validated
    @GetMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public void login(@RequestParam @Size(max = 4048) String code,
                      @Size(max = 4048) @RequestParam String scope,
                      @Size(max = 4048) @RequestParam(required = false) String state,
                      @CookieValue(name = GOOGLE_OAUTH_STATE_COOKIE, required = false) String stateCookieToken,
                      HttpServletResponse response) throws IOException {
        googleOAuthCallbackManager.login(code, scope, state, stateCookieToken, response);
        response.sendRedirect(feProperties.getHomeUrl());
    }

    @Validated
    @GetMapping("/attach-mail")
    @ResponseStatus(HttpStatus.OK)
    public void attachMail(@RequestParam @Size(max = 4048) String code,
                           @Size(max = 4048) @RequestParam String scope,
                           @Size(max = 4048) @RequestParam String state,
                           @CookieValue(name = GOOGLE_OAUTH_STATE_COOKIE, required = false) String stateCookieToken,
                           HttpServletResponse response) throws IOException {
        googleOAuthCallbackManager.attachMail(code, scope, state, stateCookieToken, response);
        response.sendRedirect(feProperties.getHomeUrl());
    }

    @Validated
    @GetMapping("/attach-calendar")
    @ResponseStatus(HttpStatus.OK)
    public void attachCalendar(@RequestParam @Size(max = 4048) String code,
                               @Size(max = 4048) @RequestParam String scope,
                               @Size(max = 4048) @RequestParam String state,
                               @CookieValue(name = GOOGLE_OAUTH_STATE_COOKIE, required = false) String stateCookieToken,
                               HttpServletResponse response) throws IOException {
        googleOAuthCallbackManager.attachCalendar(code, scope, state, stateCookieToken, response);
        response.sendRedirect(feProperties.getHomeUrl());
    }
}
