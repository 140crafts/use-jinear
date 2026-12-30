package co.jinear.core.service.account;

import co.jinear.core.converter.account.AccountCommunicationPermissionDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.entity.account.AccountCommunicationPermission;
import co.jinear.core.model.vo.account.UpdateAccountCommunicationPermissionsVo;
import co.jinear.core.repository.AccountCommunicationPermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountCommunicationPermissionService {

    private final AccountCommunicationPermissionRepository accountCommunicationPermissionRepository;
    private final AccountCommunicationPermissionDtoConverter accountCommunicationPermissionDtoConverter;
    private final AccountRetrieveService accountRetrieveService;

    public AccountCommunicationPermissionDto initialize(String accountId) {
        log.info("Initialize account communication permission has started. accountId: {}", accountId);
        validateAccountDontHaveAnyPermissionInitialized(accountId);
        AccountCommunicationPermission saved = createInitialPermission(accountId);
        return accountCommunicationPermissionDtoConverter.convert(saved);
    }

    public AccountCommunicationPermissionDto retrieve(String accountId) {
        log.info("Retrieve account communication permission has started. accountId: {}", accountId);
        return accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(accountId)
                .map(accountCommunicationPermissionDtoConverter::convert)
                .orElseGet(() -> initialize(accountId));
    }

    public AccountCommunicationPermissionDto update(UpdateAccountCommunicationPermissionsVo updateAccountCommunicationPermissionsVo) {
        log.info("Update account communication permission has started. updateAccountCommunicationPermissionsVo: {}", updateAccountCommunicationPermissionsVo);
        validateAccountIsNotAgent(updateAccountCommunicationPermissionsVo.getAccountId());
        AccountCommunicationPermission communicationPermission = retrieveEntity(updateAccountCommunicationPermissionsVo.getAccountId());
        communicationPermission.setEmail(updateAccountCommunicationPermissionsVo.getEmail());
        communicationPermission.setPushNotification(updateAccountCommunicationPermissionsVo.getPushNotification());
        AccountCommunicationPermission saved = accountCommunicationPermissionRepository.save(communicationPermission);
        log.info("Update account communication permission has completed.");
        return accountCommunicationPermissionDtoConverter.convert(saved);
    }

    public AccountCommunicationPermissionDto updatePushNotification(String accountId, Boolean pushNotification) {
        log.info("Update account push notification communication permission has started. accountId: {}, pushNotification: {}", accountId, pushNotification);
        validateAccountIsNotAgent(accountId);
        AccountCommunicationPermission communicationPermission = retrieveEntity(accountId);
        communicationPermission.setPushNotification(pushNotification);
        AccountCommunicationPermission saved = accountCommunicationPermissionRepository.save(communicationPermission);
        log.info("Update account  push notification communication permission has completed.");
        return accountCommunicationPermissionDtoConverter.convert(saved);
    }

    private AccountCommunicationPermission retrieveEntity(String accountId) {
        log.info("Retrieve account communication permission has started. accountId: {}", accountId);
        return accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(accountId)
                .orElseGet(() -> createInitialPermission(accountId));
    }

    private void validateAccountDontHaveAnyPermissionInitialized(String accountId) {
        accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(accountId).ifPresent(p -> {
            throw new BusinessException();
        });
    }

    private void validateAccountIsNotAgent(String accountId) {
        if (accountRetrieveService.isAccountAgent(accountId)) {
            log.info("Update communication permission is refused because the account is an agent. accountId: {}", accountId);
            throw new BusinessException("account.agent-communication-permission-change-not-allowed");
        }
    }

    private AccountCommunicationPermission createInitialPermission(String accountId) {
        boolean emailPermission = !accountRetrieveService.isAccountAgent(accountId);
        AccountCommunicationPermission communicationPermission = new AccountCommunicationPermission();
        communicationPermission.setAccountId(accountId);
        communicationPermission.setEmail(emailPermission);
        communicationPermission.setPushNotification(Boolean.FALSE);
        return accountCommunicationPermissionRepository.save(communicationPermission);
    }
}
