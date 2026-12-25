package co.jinear.core.manager.account;

import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.model.request.account.AccountTourStateUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.account.AccountFlagService;
import co.jinear.core.validator.account.AccountTourStateValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountFlagManager {

    private final SessionInfoService sessionInfoService;
    private final AccountTourStateValidator accountTourStateValidator;
    private final AccountFlagService accountFlagService;

    public BaseResponse updateTourState(AccountTourStateUpdateRequest accountTourStateUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        AccountTourState tourState = accountTourStateUpdateRequest.getTourState();
        accountTourStateValidator.validateAccountCanSet(tourState);
        log.info("Update tour state has started. currentAccountId: {}, tourState: {}", currentAccountId, tourState);
        accountFlagService.setTourState(currentAccountId, tourState);
        return new BaseResponse();
    }
}
