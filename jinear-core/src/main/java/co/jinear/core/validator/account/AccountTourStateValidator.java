package co.jinear.core.validator.account;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.account.AccountTourState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

@Slf4j
@Component
public class AccountTourStateValidator {

    private static final Set<AccountTourState> STATES_THAT_THE_ACCOUNT_CAN_SET = EnumSet.of(AccountTourState.COMPLETED, AccountTourState.SKIPPED);

    public void validateAccountCanSet(AccountTourState tourState) {
        if (!STATES_THAT_THE_ACCOUNT_CAN_SET.contains(tourState)) {
            log.info("Account can not set this tour state. tourState: {}", tourState);
            throw new BusinessException("common.error.system.validation-fail");
        }
    }
}
