package co.jinear.core.service.account;

import co.jinear.core.converter.account.AccountDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.model.enumtype.account.AccountType;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.username.UsernameRelatedObjectType;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.model.vo.account.UpdateAccountCommunicationPermissionsVo;
import co.jinear.core.model.vo.account.password.AccountPasswordVo;
import co.jinear.core.model.vo.username.InitializeUsernameVo;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.repository.AccountRepository;
import co.jinear.core.service.slack.SlackService;
import co.jinear.core.service.username.UsernameService;
import co.jinear.core.service.workspace.WorkspaceInitializeService;
import co.jinear.core.system.NormalizeHelper;
import co.jinear.core.system.RandomHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountInitializeService {

    private static final String AGENT_FALLBACK_USERNAME = "agent";

    private final AccountRetrieveService accountRetrieveService;
    private final AccountRoleService accountRoleService;
    private final UsernameService usernameService;
    private final AccountPasswordService accountPasswordService;
    private final AccountRepository accountRepository;
    private final AccountMailConfirmationService accountMailConfirmationService;
    private final AccountDtoConverter accountDtoConverter;
    private final AccountCommunicationPermissionService accountCommunicationPermissionService;
    private final AccountFlagService accountFlagService;
    private final SlackService slackService;
    private final WorkspaceInitializeService workspaceInitializeService;

    @Transactional
    public AccountDto initializeAccount(AccountInitializeVo accountInitializeVo) {
        log.info("Account initialize has started. accountInitializeVo: {}", accountInitializeVo);
        replaceEmailWithNormalizedEmail(accountInitializeVo);
        validateEmail(accountInitializeVo);
        Account account = createAccount(accountInitializeVo);
        assignUserRole(account);
        initializeUsername(account);
        initializeCommunicationPermissions(account);
        offerTour(account);
        initializeAccountPassword(account, accountInitializeVo);
        sendMailConfirmationMail(account, accountInitializeVo);
        if (!Boolean.TRUE.equals(accountInitializeVo.getInitialWorkspaceCreationSkipped())) {
            createInitialWorkspace(account, accountInitializeVo.getLocale());
        }
        log.info("Account initialize has ended.");
        slackService.sendEventMessage(String.format("New Account with email: %s", accountInitializeVo.getEmail()));
        return accountDtoConverter.map(account);
    }

    @Transactional
    public AccountDto initializeAgentAccount(String agentName, LocaleType locale) {
        log.info("Agent account initialize has started. agentName: {}", agentName);
        Account account = new Account();
        account.setEmailConfirmed(Boolean.FALSE);
        account.setLocaleType(locale);
        account.setGhost(Boolean.FALSE);
        account.setAccountType(AccountType.AGENT);
        Account saved = accountRepository.save(account);
        assignUserRole(saved);
        initializeAgentUsername(saved, agentName);
        turnOffCommunicationChannels(saved);
        log.info("Agent account initialize has ended. accountId: {}", saved.getAccountId());
        return accountDtoConverter.map(saved);
    }

    private void initializeAgentUsername(Account account, String agentName) {
        String usernameFromName = NormalizeHelper.normalizeUsernameReplaceSpaces(agentName);
        InitializeUsernameVo initializeUsernameVo = new InitializeUsernameVo();
        initializeUsernameVo.setUsername(StringUtils.isBlank(usernameFromName) ? AGENT_FALLBACK_USERNAME : usernameFromName);
        initializeUsernameVo.setRelatedObjectId(account.getAccountId());
        initializeUsernameVo.setRelatedObjectType(UsernameRelatedObjectType.ACCOUNT);
        initializeUsernameVo.setAppendRandomStrOnCollision(Boolean.TRUE);
        usernameService.assignUsername(initializeUsernameVo);
    }

    private void turnOffCommunicationChannels(Account account) {
        accountCommunicationPermissionService.initialize(account.getAccountId());
        UpdateAccountCommunicationPermissionsVo updateAccountCommunicationPermissionsVo = new UpdateAccountCommunicationPermissionsVo();
        updateAccountCommunicationPermissionsVo.setAccountId(account.getAccountId());
        updateAccountCommunicationPermissionsVo.setEmail(Boolean.FALSE);
        updateAccountCommunicationPermissionsVo.setPushNotification(Boolean.FALSE);
        accountCommunicationPermissionService.update(updateAccountCommunicationPermissionsVo);
    }

    private Account createAccount(AccountInitializeVo accountInitializeVo) {
        log.info("Account create has started.");
        Account account = new Account();
        account.setEmail(accountInitializeVo.getEmail());
        account.setEmailConfirmed(accountInitializeVo.getEmailConfirmed());
        account.setLocaleType(accountInitializeVo.getLocale());
        account.setGhost(Boolean.FALSE);
        account.setAccountType(AccountType.USER);
        Account saved = accountRepository.save(account);
        log.info("Account create has finished. accountId: {}", saved.getAccountId());
        return saved;
    }

    private void replaceEmailWithNormalizedEmail(AccountInitializeVo accountInitializeVo) {
        String normalizedEmail = NormalizeHelper.normalizeEmail(accountInitializeVo.getEmail());
        accountInitializeVo.setEmail(normalizedEmail);
    }

    private void validateEmail(AccountInitializeVo accountInitializeVo) {
        if (Objects.isNull(accountInitializeVo.getEmail())) {
            throw new BusinessException();
        }
        validateEmailIsNotUsed(accountInitializeVo.getEmail());
    }

    private void validateEmailIsNotUsed(String email) {
        accountRetrieveService.retrieveByEmailOptional(email)
                .ifPresent(accountDto -> {
                    throw new BusinessException("account.email-in-use");
                });
    }

    private void assignUserRole(Account account) {
        accountRoleService.assignRoleToAccount(account.getAccountId(), RoleType.USER);
    }

    private void initializeAccountPassword(Account account, AccountInitializeVo accountInitializeVo) {
        String password = Optional.of(accountInitializeVo)
                .map(AccountInitializeVo::getPassword)
                .orElseGet(RandomHelper::generateRandomPassword);
        Boolean autoGenerated = StringUtils.isBlank(accountInitializeVo.getPassword());
        Boolean changeRequired = Boolean.TRUE.equals(accountInitializeVo.getPasswordChangeRequired());
        AccountPasswordVo accountPasswordVo = AccountPasswordVo.builder()
                .accountId(account.getAccountId())
                .autoGenerated(autoGenerated)
                .changeRequired(changeRequired)
                .clearText(password)
                .build();
        accountPasswordService.createPassword(accountPasswordVo);
    }

    private void initializeUsername(Account account) {
        String username = getUsernameFromEmail(account);
        InitializeUsernameVo initializeUsernameVo = new InitializeUsernameVo();
        initializeUsernameVo.setUsername(username);
        initializeUsernameVo.setRelatedObjectId(account.getAccountId());
        initializeUsernameVo.setRelatedObjectType(UsernameRelatedObjectType.ACCOUNT);
        initializeUsernameVo.setAppendRandomStrOnCollision(Boolean.TRUE);
        usernameService.assignUsername(initializeUsernameVo);
    }

    private void sendMailConfirmationMail(Account account, AccountInitializeVo accountInitializeVo) {
        Optional.of(accountInitializeVo)
                .map(AccountInitializeVo::getEmailConfirmed)
                .filter(Boolean.FALSE::equals)
                .ifPresent(bool -> {
                    LocaleType localeType = Optional.of(accountInitializeVo)
                            .map(AccountInitializeVo::getLocale)
                            .orElse(LocaleType.EN);
                    accountMailConfirmationService.sendConfirmEmailMail(account.getAccountId(), localeType);
                });
    }

    private String getUsernameFromEmail(Account account) {
        return Optional.of(account)
                .map(Account::getEmail)
                .map(email -> email.split("@"))
                .map(strings -> strings[0])
                .orElseThrow(BusinessException::new);
    }

    private void initializeCommunicationPermissions(Account account) {
        accountCommunicationPermissionService.initialize(account.getAccountId());
    }

    private void offerTour(Account account) {
        accountFlagService.setTourState(account.getAccountId(), AccountTourState.WAITING);
    }


    private void createInitialWorkspace(Account account, LocaleType locale) {
        String username = getUsernameFromEmail(account);
        WorkspaceInitializeVo workspaceInitializeVo = new WorkspaceInitializeVo();
        workspaceInitializeVo.setOwnerId(account.getAccountId());
        workspaceInitializeVo.setTitle(username);
        workspaceInitializeVo.setHandle(username);
        workspaceInitializeVo.setVisibility(WorkspaceVisibilityType.HIDDEN_LISTED);
        workspaceInitializeVo.setJoinType(WorkspaceJoinType.NEVER);
        workspaceInitializeVo.setAppendRandomStrOnCollision(Boolean.TRUE);
        workspaceInitializeVo.setLocale(locale);
        workspaceInitializeService.initializeWorkspace(workspaceInitializeVo);
    }
}
