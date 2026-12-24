package co.jinear.core.controller.account;

import co.jinear.core.manager.account.AccountFlagManager;
import co.jinear.core.model.request.account.AccountTourStateUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "v1/account/flag")
public class AccountFlagController {

    private final AccountFlagManager accountFlagManager;

    @PutMapping("/tour-state")
    @ResponseStatus(HttpStatus.OK)
    public BaseResponse updateTourState(@Valid @RequestBody AccountTourStateUpdateRequest accountTourStateUpdateRequest) {
        return accountFlagManager.updateTourState(accountTourStateUpdateRequest);
    }
}
