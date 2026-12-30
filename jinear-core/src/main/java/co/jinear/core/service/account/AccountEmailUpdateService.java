package co.jinear.core.service.account;

import co.jinear.core.config.properties.GenericJinearProperties;
import co.jinear.core.config.properties.MailProperties;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.token.TokenDto;
import co.jinear.core.model.enumtype.account.AccountType;
import co.jinear.core.model.enumtype.passive.PassiveReason;
import co.jinear.core.model.enumtype.token.TokenType;
import co.jinear.core.service.token.TokenService;
import co.jinear.core.system.NormalizeHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountEmailUpdateService {

    private static final List<TokenType> TOKEN_TYPES_SENT_TO_EMAIL_OF_ACCOUNT = List.of(TokenType.CONFIRM_EMAIL, TokenType.RESET_PASSWORD);

    private final AccountRetrieveService accountRetrieveService;
    private final AccountUpdateService accountUpdateService;
    private final TokenService tokenService;
    private final MailProperties mailProperties;
    private final GenericJinearProperties genericJinearProperties;

    @Transactional
    public void updateEmail(String accountId, String email, String updatedByAccountId) {
        log.info("Update email has started. accountId: {}, updatedByAccountId: {}", accountId, updatedByAccountId);
        String normalizedEmail = NormalizeHelper.normalizeEmail(email);
        AccountDto accountDto = accountRetrieveService.retrieve(accountId);
        validateAccountIsNotDeleted(accountDto);
        validateAccountIsNotAgent(accountDto);
        validateAccountIsNotConfiguredAdminAccount(accountDto);
        validateEmailIsNotUsedByAnotherAccount(accountId, normalizedEmail);
        boolean emailConfirmed = !mailProperties.isMailConfigured();
        accountUpdateService.updateEmailAndEmailConfirmed(accountId, normalizedEmail, emailConfirmed);
        passivizeTokensSentToPreviousEmail(accountId, updatedByAccountId);
        log.info("Update email has finished. accountId: {}, emailConfirmed: {}", accountId, emailConfirmed);
    }

    private void validateAccountIsNotDeleted(AccountDto accountDto) {
        if (Boolean.TRUE.equals(accountDto.getGhost())) {
            throw new NotFoundException();
        }
    }

    private void validateAccountIsNotAgent(AccountDto accountDto) {
        if (AccountType.AGENT.equals(accountDto.getAccountType())) {
            log.info("Update email is refused because the account is an agent. accountId: {}", accountDto.getAccountId());
            throw new BusinessException("account.agent-email-change-not-allowed");
        }
    }

    private void validateAccountIsNotConfiguredAdminAccount(AccountDto accountDto) {
        if (isConfiguredAdminAccount(accountDto)) {
            log.info("Update email is refused because the account is the configured admin account. accountId: {}", accountDto.getAccountId());
            throw new BusinessException("account.configured-admin-email-change-not-allowed");
        }
    }

    private boolean isConfiguredAdminAccount(AccountDto accountDto) {
        boolean managementEnabled = Boolean.TRUE.equals(genericJinearProperties.getManagementEnabled());
        String normalizedAdminEmail = NormalizeHelper.normalizeEmail(genericJinearProperties.getAdminEmail());
        String normalizedAccountEmail = NormalizeHelper.normalizeEmail(accountDto.getEmail());
        return managementEnabled && StringUtils.hasText(normalizedAdminEmail) && normalizedAdminEmail.equals(normalizedAccountEmail);
    }

    private void validateEmailIsNotUsedByAnotherAccount(String accountId, String normalizedEmail) {
        accountRetrieveService.retrieveByEmailOptional(normalizedEmail)
                .map(AccountDto::getAccountId)
                .filter(Predicate.not(accountId::equals))
                .ifPresent(this::throwEmailInUseByAnotherAccount);
    }

    private void throwEmailInUseByAnotherAccount(String accountIdWithSameEmail) {
        throw new BusinessException("account.email-in-use-by-another-account");
    }

    private void passivizeTokensSentToPreviousEmail(String accountId, String updatedByAccountId) {
        TOKEN_TYPES_SENT_TO_EMAIL_OF_ACCOUNT.stream()
                .map(tokenType -> tokenService.retrieveValidTokenWithRelatedObject(accountId, tokenType))
                .flatMap(Optional::stream)
                .map(TokenDto::getTokenId)
                .forEach(tokenId -> tokenService.passivizeToken(tokenId, updatedByAccountId, PassiveReason.USER_ACTION));
    }
}
