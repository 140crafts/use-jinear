package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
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
import co.jinear.core.model.vo.account.password.AccountPasswordVo;
import co.jinear.core.model.vo.username.InitializeUsernameVo;
import co.jinear.core.model.vo.workspace.WorkspaceInitializeVo;
import co.jinear.core.repository.AccountRepository;
import co.jinear.core.service.slack.SlackService;
import co.jinear.core.service.username.UsernameService;
import co.jinear.core.service.workspace.WorkspaceInitializeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountInitializeServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String EMAIL = "newcomer@jinear.test";
    private static final String EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES = "  NewComer@Jinear.TEST ";
    private static final String USERNAME_FROM_EMAIL = "newcomer";
    private static final String PASSWORD = "strong-password";

    @Mock
    private AccountRetrieveService accountRetrieveService;
    @Mock
    private AccountRoleService accountRoleService;
    @Mock
    private UsernameService usernameService;
    @Mock
    private AccountPasswordService accountPasswordService;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AccountMailConfirmationService accountMailConfirmationService;
    @Mock
    private AccountDtoConverter accountDtoConverter;
    @Mock
    private AccountCommunicationPermissionService accountCommunicationPermissionService;
    @Mock
    private AccountFlagService accountFlagService;
    @Mock
    private SlackService slackService;
    @Mock
    private WorkspaceInitializeService workspaceInitializeService;

    private AccountInitializeService accountInitializeService;

    @BeforeEach
    void setUp() {
        accountInitializeService = new AccountInitializeService(
                accountRetrieveService,
                accountRoleService,
                usernameService,
                accountPasswordService,
                accountRepository,
                accountMailConfirmationService,
                accountDtoConverter,
                accountCommunicationPermissionService,
                accountFlagService,
                slackService,
                workspaceInitializeService
        );
    }

    @Test
    void should_initialize_account_with_role_username_permissions_password_and_workspace() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.TR);
        AccountDto accountDto = new AccountDto();
        stubNewAccount(accountDto);

        AccountDto initialized = accountInitializeService.initializeAccount(accountInitializeVo);

        assertThat(initialized).isSameAs(accountDto);
        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        ArgumentCaptor<InitializeUsernameVo> usernameCaptor = ArgumentCaptor.forClass(InitializeUsernameVo.class);
        ArgumentCaptor<AccountPasswordVo> passwordCaptor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        ArgumentCaptor<WorkspaceInitializeVo> workspaceCaptor = ArgumentCaptor.forClass(WorkspaceInitializeVo.class);
        InOrder inOrder = Mockito.inOrder(accountRetrieveService, accountRepository, accountRoleService, usernameService, accountCommunicationPermissionService, accountFlagService, accountPasswordService, workspaceInitializeService, slackService, accountDtoConverter);
        inOrder.verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
        inOrder.verify(accountRepository).save(accountCaptor.capture());
        inOrder.verify(accountRoleService).assignRoleToAccount(ACCOUNT_ID, RoleType.USER);
        inOrder.verify(usernameService).assignUsername(usernameCaptor.capture());
        inOrder.verify(accountCommunicationPermissionService).initialize(ACCOUNT_ID);
        inOrder.verify(accountFlagService).setTourState(ACCOUNT_ID, AccountTourState.WAITING);
        inOrder.verify(accountPasswordService).createPassword(passwordCaptor.capture());
        inOrder.verify(workspaceInitializeService).initializeWorkspace(workspaceCaptor.capture());
        inOrder.verify(slackService).sendEventMessage("New Account with email: " + EMAIL);
        inOrder.verify(accountDtoConverter).map(any(Account.class));
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(accountMailConfirmationService);
        Account saved = accountCaptor.getValue();
        assertThat(saved.getEmail()).isEqualTo(EMAIL);
        assertThat(saved.getEmailConfirmed()).isTrue();
        assertThat(saved.getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(saved.getGhost()).isFalse();
        assertThat(saved.getAccountType()).isEqualTo(AccountType.USER);
        InitializeUsernameVo initializeUsernameVo = usernameCaptor.getValue();
        assertThat(initializeUsernameVo.getUsername()).isEqualTo(USERNAME_FROM_EMAIL);
        assertThat(initializeUsernameVo.getRelatedObjectId()).isEqualTo(ACCOUNT_ID);
        assertThat(initializeUsernameVo.getRelatedObjectType()).isEqualTo(UsernameRelatedObjectType.ACCOUNT);
        assertThat(initializeUsernameVo.getAppendRandomStrOnCollision()).isTrue();
        AccountPasswordVo accountPasswordVo = passwordCaptor.getValue();
        assertThat(accountPasswordVo.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(accountPasswordVo.getClearText()).isEqualTo(PASSWORD);
        assertThat(accountPasswordVo.getAutoGenerated()).isFalse();
        assertThat(accountPasswordVo.getChangeRequired()).isFalse();
        WorkspaceInitializeVo workspaceInitializeVo = workspaceCaptor.getValue();
        assertThat(workspaceInitializeVo.getOwnerId()).isEqualTo(ACCOUNT_ID);
        assertThat(workspaceInitializeVo.getTitle()).isEqualTo(USERNAME_FROM_EMAIL);
        assertThat(workspaceInitializeVo.getHandle()).isEqualTo(USERNAME_FROM_EMAIL);
        assertThat(workspaceInitializeVo.getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_LISTED);
        assertThat(workspaceInitializeVo.getJoinType()).isEqualTo(WorkspaceJoinType.NEVER);
        assertThat(workspaceInitializeVo.getAppendRandomStrOnCollision()).isTrue();
        assertThat(workspaceInitializeVo.getLocale()).isEqualTo(LocaleType.TR);
    }

    @Test
    void should_generate_random_password_that_needs_no_change_when_password_is_not_given() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(null, Boolean.TRUE, LocaleType.EN);
        stubNewAccount(new AccountDto());

        accountInitializeService.initializeAccount(accountInitializeVo);

        ArgumentCaptor<AccountPasswordVo> passwordCaptor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        verify(accountPasswordService).createPassword(passwordCaptor.capture());
        AccountPasswordVo accountPasswordVo = passwordCaptor.getValue();
        assertThat(accountPasswordVo.getAutoGenerated()).isTrue();
        assertThat(accountPasswordVo.getChangeRequired()).isFalse();
        assertThat(accountPasswordVo.getClearText()).isNotBlank();
    }

    @Test
    void should_create_password_that_needs_change_when_password_change_is_required() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        accountInitializeVo.setPasswordChangeRequired(Boolean.TRUE);
        stubNewAccount(new AccountDto());

        accountInitializeService.initializeAccount(accountInitializeVo);

        ArgumentCaptor<AccountPasswordVo> passwordCaptor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        verify(accountPasswordService).createPassword(passwordCaptor.capture());
        AccountPasswordVo accountPasswordVo = passwordCaptor.getValue();
        assertThat(accountPasswordVo.getClearText()).isEqualTo(PASSWORD);
        assertThat(accountPasswordVo.getAutoGenerated()).isFalse();
        assertThat(accountPasswordVo.getChangeRequired()).isTrue();
    }

    @Test
    void should_create_password_that_needs_no_change_when_password_change_required_is_null() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        accountInitializeVo.setPasswordChangeRequired(null);
        stubNewAccount(new AccountDto());

        accountInitializeService.initializeAccount(accountInitializeVo);

        ArgumentCaptor<AccountPasswordVo> passwordCaptor = ArgumentCaptor.forClass(AccountPasswordVo.class);
        verify(accountPasswordService).createPassword(passwordCaptor.capture());
        AccountPasswordVo accountPasswordVo = passwordCaptor.getValue();
        assertThat(accountPasswordVo.getChangeRequired()).isFalse();
    }

    @Test
    void should_send_confirmation_mail_in_requested_locale_when_email_is_not_confirmed() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.FALSE, LocaleType.TR);
        stubNewAccount(new AccountDto());

        accountInitializeService.initializeAccount(accountInitializeVo);

        verify(accountMailConfirmationService).sendConfirmEmailMail(ACCOUNT_ID, LocaleType.TR);
    }

    @Test
    void should_send_confirmation_mail_in_english_when_locale_is_not_given() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.FALSE, null);
        stubNewAccount(new AccountDto());

        accountInitializeService.initializeAccount(accountInitializeVo);

        verify(accountMailConfirmationService).sendConfirmEmailMail(ACCOUNT_ID, LocaleType.EN);
    }

    @Test
    void should_skip_initial_workspace_when_requested() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        accountInitializeVo.setInitialWorkspaceCreationSkipped(Boolean.TRUE);
        stubNewAccount(new AccountDto());

        accountInitializeService.initializeAccount(accountInitializeVo);

        verifyNoInteractions(workspaceInitializeService);
    }

    @Test
    void should_check_and_store_email_in_lower_case_without_spaces_when_email_has_capital_letters_and_spaces() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        accountInitializeVo.setEmail(EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES);
        AccountDto accountDto = new AccountDto();
        stubNewAccount(accountDto);

        accountInitializeService.initializeAccount(accountInitializeVo);

        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        ArgumentCaptor<InitializeUsernameVo> usernameCaptor = ArgumentCaptor.forClass(InitializeUsernameVo.class);
        verify(accountRetrieveService).retrieveByEmailOptional(EMAIL);
        verify(accountRepository).save(accountCaptor.capture());
        verify(usernameService).assignUsername(usernameCaptor.capture());
        verify(slackService).sendEventMessage("New Account with email: " + EMAIL);
        assertThat(accountCaptor.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(usernameCaptor.getValue().getUsername()).isEqualTo(USERNAME_FROM_EMAIL);
    }

    @Test
    void should_refuse_email_in_use_when_new_email_differs_only_in_letter_case() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        accountInitializeVo.setEmail(EMAIL_WITH_CAPITAL_LETTERS_AND_SPACES);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(new AccountDto()));

        assertThatThrownBy(() -> accountInitializeService.initializeAccount(accountInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.email-in-use");

        verifyNoInteractions(accountRepository, accountRoleService, usernameService, accountPasswordService, workspaceInitializeService, slackService);
    }

    @Test
    void should_throw_exception_when_email_is_in_use() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.of(new AccountDto()));

        assertThatThrownBy(() -> accountInitializeService.initializeAccount(accountInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.email-in-use");

        verifyNoInteractions(accountRepository, accountRoleService, usernameService, accountPasswordService, workspaceInitializeService, slackService);
    }

    @Test
    void should_throw_exception_when_email_is_missing() {
        AccountInitializeVo accountInitializeVo = buildAccountInitializeVo(PASSWORD, Boolean.TRUE, LocaleType.EN);
        accountInitializeVo.setEmail(null);

        assertThatThrownBy(() -> accountInitializeService.initializeAccount(accountInitializeVo))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(accountRetrieveService, accountRepository);
    }

    private void stubNewAccount(AccountDto accountDto) {
        when(accountRetrieveService.retrieveByEmailOptional(EMAIL)).thenReturn(Optional.empty());
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
            Account account = invocation.getArgument(0);
            account.setAccountId(ACCOUNT_ID);
            return account;
        });
        when(accountDtoConverter.map(any(Account.class))).thenReturn(accountDto);
    }

    private AccountInitializeVo buildAccountInitializeVo(String password, Boolean emailConfirmed, LocaleType locale) {
        AccountInitializeVo accountInitializeVo = new AccountInitializeVo();
        accountInitializeVo.setEmail(EMAIL);
        accountInitializeVo.setPassword(password);
        accountInitializeVo.setEmailConfirmed(emailConfirmed);
        accountInitializeVo.setLocale(locale);
        return accountInitializeVo;
    }
}
