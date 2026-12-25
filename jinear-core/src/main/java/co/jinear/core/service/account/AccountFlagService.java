package co.jinear.core.service.account;

import co.jinear.core.model.entity.account.AccountFlag;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.repository.AccountFlagRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountFlagService {

    private final AccountFlagRepository accountFlagRepository;

    @Transactional
    public void setTourState(String accountId, AccountTourState tourState) {
        log.info("Set account tour state has started. accountId: {}, tourState: {}", accountId, tourState);
        saveFlag(accountId, AccountFlagType.TOUR_STATE, tourState.getValue());
    }

    private void saveFlag(String accountId, AccountFlagType accountFlagType, Integer flagValue) {
        AccountFlag accountFlag = accountFlagRepository.findByAccountIdAndFlagType(accountId, accountFlagType)
                .orElseGet(() -> buildFlag(accountId, accountFlagType));
        accountFlag.setFlagValue(flagValue);
        accountFlagRepository.save(accountFlag);
    }

    private AccountFlag buildFlag(String accountId, AccountFlagType accountFlagType) {
        AccountFlag accountFlag = new AccountFlag();
        accountFlag.setAccountId(accountId);
        accountFlag.setFlagType(accountFlagType);
        return accountFlag;
    }
}
