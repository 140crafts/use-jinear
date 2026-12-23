package co.jinear.core.controller.account;

import co.jinear.core.manager.account.AccountSessionManager;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.auth.AccountSessionListingResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/account/session")
public class AccountSessionController {

    private final AccountSessionManager accountSessionManager;

    @GetMapping("/list")
    @ResponseStatus(HttpStatus.OK)
    public AccountSessionListingResponse retrieveSessions() {
        return accountSessionManager.retrieveSessions();
    }

    @DeleteMapping("/{sessionInfoId}")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse endSession(@PathVariable String sessionInfoId) {
        return accountSessionManager.endSession(sessionInfoId);
    }

    @PostMapping("/end-others")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse endOtherSessions() {
        return accountSessionManager.endOtherSessions();
    }
}
