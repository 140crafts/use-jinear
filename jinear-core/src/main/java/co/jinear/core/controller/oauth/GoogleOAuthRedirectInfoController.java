package co.jinear.core.controller.oauth;

import co.jinear.core.manager.oauth.GoogleOAuthRedirectInfoManager;
import co.jinear.core.model.request.oauth.RetrieveMobileLoginRedirectInfoRequest;
import co.jinear.core.model.response.auth.AuthRedirectInfoResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/oauth/google/redirect-info")
public class GoogleOAuthRedirectInfoController {

    private final GoogleOAuthRedirectInfoManager googleOAuthRedirectInfoManager;

    @GetMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AuthRedirectInfoResponse retrieveLoginRedirectInfo(HttpServletResponse response) {
        return googleOAuthRedirectInfoManager.retrieveLoginRedirectUrl(response);
    }

    @PostMapping("/mobile-login")
    @ResponseStatus(HttpStatus.OK)
    public AuthRedirectInfoResponse retrieveMobileLoginRedirectInfo(@Valid @RequestBody RetrieveMobileLoginRedirectInfoRequest retrieveMobileLoginRedirectInfoRequest) {
        return googleOAuthRedirectInfoManager.retrieveMobileLoginRedirectUrl(retrieveMobileLoginRedirectInfoRequest);
    }

    @Validated
    @GetMapping("/attach-mail")
    @ResponseStatus(HttpStatus.OK)
    public AuthRedirectInfoResponse retrieveAccountAttachRedirectUrl(@RequestParam @Size(max = 26) String workspaceId, HttpServletResponse response) {
        return googleOAuthRedirectInfoManager.retrieveAttachMailUrl(workspaceId, response);
    }

    @Validated
    @GetMapping("/attach-calendar")
    @ResponseStatus(HttpStatus.OK)
    public AuthRedirectInfoResponse retrieveCalendarAttachRedirectUrl(@RequestParam @Size(max = 26) String workspaceId, HttpServletResponse response) {
        return googleOAuthRedirectInfoManager.retrieveAttachCalendarUrl(workspaceId, response);
    }
}
