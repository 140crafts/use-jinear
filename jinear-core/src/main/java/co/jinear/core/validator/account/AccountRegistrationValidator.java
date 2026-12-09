package co.jinear.core.validator.account;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.service.management.InstanceFlagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountRegistrationValidator {

    private final InstanceFlagService instanceFlagService;

    public void validateRegistrationIsOpen() {
        boolean isRegistrationOpen = instanceFlagService.isEnabled(InstanceFlagType.REGISTER_WITH_MAIL);
        if (!isRegistrationOpen) {
            log.info("New account is refused because registration is closed on this instance.");
            throw new BusinessException("account.registration-closed");
        }
    }
}
