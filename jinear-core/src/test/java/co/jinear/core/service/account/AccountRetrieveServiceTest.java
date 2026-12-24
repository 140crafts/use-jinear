package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.AccountDtoConverter;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.media.AccessibleMediaDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import co.jinear.core.repository.AccountRepository;
import co.jinear.core.service.media.MediaRetrieveService;
import co.jinear.core.service.workspace.WorkspaceDisplayPreferenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountRetrieveServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String OTHER_ACCOUNT_ID = "account-2";
    private static final String EMAIL = "user@jinear.test";
    private static final String EMAIL_IN_CAPITALS_WITH_SPACES = " USER@JINEAR.TEST  ";
    private static final int ALL_ACCOUNTS_PAGE_SIZE = 50;

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private MediaRetrieveService mediaRetrieveService;
    @Mock
    private WorkspaceDisplayPreferenceService workspaceDisplayPreferenceService;
    @Mock
    private AccountDtoConverter accountDtoConverter;
    @Mock
    private PlainAccountProfileDtoConverter plainAccountProfileDtoConverter;

    private AccountRetrieveService accountRetrieveService;

    @BeforeEach
    void setUp() {
        accountRetrieveService = new AccountRetrieveService(
                accountRepository,
                mediaRetrieveService,
                workspaceDisplayPreferenceService,
                accountDtoConverter,
                plainAccountProfileDtoConverter
        );
    }

    @Test
    void should_retrieve_active_account_by_id() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(accountDtoConverter.map(account)).thenReturn(accountDto);

        AccountDto retrieved = accountRetrieveService.retrieve(ACCOUNT_ID);

        assertThat(retrieved).isSameAs(accountDto);
    }

    @Test
    void should_throw_not_found_when_account_does_not_exist() {
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountRetrieveService.retrieve(ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_throw_not_found_without_query_when_account_id_is_null() {
        assertThatThrownBy(() -> accountRetrieveService.retrieve(null))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(accountRepository);
    }

    @Test
    void should_return_empty_optional_when_account_does_not_exist() {
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        Optional<AccountDto> retrieved = accountRetrieveService.retrieveOptional(ACCOUNT_ID);

        assertThat(retrieved).isEmpty();
    }

    @Test
    void should_retrieve_account_by_email() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        when(accountRepository.findByEmailAndPassiveIdIsNull(EMAIL)).thenReturn(Optional.of(account));
        when(accountDtoConverter.map(account)).thenReturn(accountDto);

        assertThat(accountRetrieveService.retrieveByEmail(EMAIL)).isSameAs(accountDto);
        assertThat(accountRetrieveService.retrieveByEmailOptional(EMAIL)).containsSame(accountDto);
    }

    @Test
    void should_look_up_account_with_normalized_email_when_email_has_capital_letters_and_spaces() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        when(accountRepository.findByEmailAndPassiveIdIsNull(EMAIL)).thenReturn(Optional.of(account));
        when(accountDtoConverter.map(account)).thenReturn(accountDto);

        assertThat(accountRetrieveService.retrieveByEmail(EMAIL_IN_CAPITALS_WITH_SPACES)).isSameAs(accountDto);
        assertThat(accountRetrieveService.retrieveByEmailOptional(EMAIL_IN_CAPITALS_WITH_SPACES)).containsSame(accountDto);
    }

    @Test
    void should_throw_not_found_when_email_does_not_exist() {
        when(accountRepository.findByEmailAndPassiveIdIsNull(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountRetrieveService.retrieveByEmail(EMAIL))
                .isInstanceOf(NotFoundException.class);
        assertThat(accountRetrieveService.retrieveByEmailOptional(EMAIL)).isEmpty();
    }

    @Test
    void should_return_empty_optional_without_query_when_email_is_null() {
        Optional<AccountDto> retrieved = accountRetrieveService.retrieveByEmailOptional(null);

        assertThat(retrieved).isEmpty();
        verifyNoInteractions(accountRepository);
    }

    @Test
    void should_retrieve_account_with_profile_picture_and_preferred_workspace() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        WorkspaceDisplayPreferenceDto workspaceDisplayPreferenceDto = new WorkspaceDisplayPreferenceDto();
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(accountDtoConverter.mapWithAccountFlags(account)).thenReturn(accountDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.of(profilePicture));
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.of(workspaceDisplayPreferenceDto));

        AccountDto retrieved = accountRetrieveService.retrieveWithBasicInfo(ACCOUNT_ID);

        assertThat(retrieved.getProfilePicture()).isSameAs(profilePicture);
        assertThat(retrieved.getWorkspaceDisplayPreference()).isSameAs(workspaceDisplayPreferenceDto);
    }

    @Test
    void should_retrieve_account_with_basic_info_when_it_has_no_picture_and_no_preference() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(accountDtoConverter.mapWithAccountFlags(account)).thenReturn(accountDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(workspaceDisplayPreferenceService.retrieveAccountPreferredWorkspaceOptional(ACCOUNT_ID)).thenReturn(Optional.empty());

        AccountDto retrieved = accountRetrieveService.retrieveWithBasicInfo(ACCOUNT_ID);

        assertThat(retrieved.getProfilePicture()).isNull();
        assertThat(retrieved.getWorkspaceDisplayPreference()).isNull();
    }

    @Test
    void should_throw_not_found_when_account_with_basic_info_does_not_exist() {
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountRetrieveService.retrieveWithBasicInfo(ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(mediaRetrieveService, workspaceDisplayPreferenceService);
    }

    @Test
    void should_retrieve_plain_profile_with_profile_picture() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        AccessibleMediaDto profilePicture = new AccessibleMediaDto();
        PlainAccountProfileDto plainAccountProfileDto = new PlainAccountProfileDto();
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(accountDtoConverter.map(account)).thenReturn(accountDto);
        when(mediaRetrieveService.retrieveProfilePictureOptional(ACCOUNT_ID)).thenReturn(Optional.of(profilePicture));
        when(plainAccountProfileDtoConverter.map(accountDto)).thenReturn(plainAccountProfileDto);

        PlainAccountProfileDto retrieved = accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID);

        assertThat(retrieved).isSameAs(plainAccountProfileDto);
        assertThat(accountDto.getProfilePicture()).isSameAs(profilePicture);
    }

    @Test
    void should_return_null_plain_profile_when_account_does_not_exist() {
        when(accountRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        PlainAccountProfileDto retrieved = accountRetrieveService.retrievePlainAccountProfile(ACCOUNT_ID);

        assertThat(retrieved).isNull();
        verifyNoInteractions(mediaRetrieveService, plainAccountProfileDtoConverter);
    }

    @Test
    void should_retrieve_all_plain_profiles() {
        Account firstAccount = new Account();
        Account secondAccount = new Account();
        PlainAccountProfileDto firstProfile = new PlainAccountProfileDto();
        PlainAccountProfileDto secondProfile = new PlainAccountProfileDto();
        List<String> accountIds = List.of(ACCOUNT_ID, OTHER_ACCOUNT_ID);
        when(accountRepository.findAllByAccountIdIsInAndPassiveIdIsNull(accountIds)).thenReturn(List.of(firstAccount, secondAccount));
        when(plainAccountProfileDtoConverter.map(firstAccount)).thenReturn(firstProfile);
        when(plainAccountProfileDtoConverter.map(secondAccount)).thenReturn(secondProfile);

        List<PlainAccountProfileDto> profiles = accountRetrieveService.retrieveAllPlainAccountProfiles(accountIds);

        assertThat(profiles).containsExactly(firstProfile, secondProfile);
    }

    @Test
    void should_tell_whether_account_exists() {
        when(accountRepository.countAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(1L);
        when(accountRepository.countAllByAccountIdAndPassiveIdIsNull(OTHER_ACCOUNT_ID)).thenReturn(0L);

        assertThat(accountRetrieveService.exist(ACCOUNT_ID)).isTrue();
        assertThat(accountRetrieveService.exist(OTHER_ACCOUNT_ID)).isFalse();
    }

    @Test
    void should_retrieve_requested_page_of_accounts_with_page_size_fifty() {
        Account account = new Account();
        AccountDto accountDto = new AccountDto();
        Page<Account> accountPage = new PageImpl<>(List.of(account));
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        when(accountRepository.findAllByGhostFalseAndPassiveIdIsNullOrderByCreatedDateDesc(pageableCaptor.capture())).thenReturn(accountPage);
        when(accountDtoConverter.map(account)).thenReturn(accountDto);

        Page<AccountDto> accounts = accountRetrieveService.retrieveAllAccounts(2);

        assertThat(accounts.getContent()).containsExactly(accountDto);
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(ALL_ACCOUNTS_PAGE_SIZE);
    }

    @Test
    void should_approximate_active_accounts_as_size_bucket() {
        when(accountRepository.countAllByGhostFalseAndPassiveIdIsNull()).thenReturn(7L);

        SizeBucket sizeBucket = accountRetrieveService.approximateActiveAccounts();

        assertThat(sizeBucket).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
        verify(accountRepository).countAllByGhostFalseAndPassiveIdIsNull();
    }
}
