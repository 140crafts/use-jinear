package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.AccountCommunicationPermissionDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.account.AccountCommunicationPermissionDto;
import co.jinear.core.model.entity.account.AccountCommunicationPermission;
import co.jinear.core.model.vo.account.UpdateAccountCommunicationPermissionsVo;
import co.jinear.core.repository.AccountCommunicationPermissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountCommunicationPermissionServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private AccountCommunicationPermissionRepository accountCommunicationPermissionRepository;
    @Mock
    private AccountCommunicationPermissionDtoConverter accountCommunicationPermissionDtoConverter;
    @Mock
    private AccountRetrieveService accountRetrieveService;

    private AccountCommunicationPermissionService accountCommunicationPermissionService;

    @BeforeEach
    void setUp() {
        accountCommunicationPermissionService = new AccountCommunicationPermissionService(
                accountCommunicationPermissionRepository,
                accountCommunicationPermissionDtoConverter,
                accountRetrieveService
        );
    }

    @Test
    void should_initialize_permission_with_email_on_and_push_notification_off() {
        AccountCommunicationPermissionDto accountCommunicationPermissionDto = new AccountCommunicationPermissionDto();
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(accountCommunicationPermissionRepository.save(any(AccountCommunicationPermission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountCommunicationPermissionDtoConverter.convert(any(AccountCommunicationPermission.class))).thenReturn(accountCommunicationPermissionDto);

        AccountCommunicationPermissionDto initialized = accountCommunicationPermissionService.initialize(ACCOUNT_ID);

        assertThat(initialized).isSameAs(accountCommunicationPermissionDto);
        ArgumentCaptor<AccountCommunicationPermission> permissionCaptor = ArgumentCaptor.forClass(AccountCommunicationPermission.class);
        verify(accountCommunicationPermissionRepository).save(permissionCaptor.capture());
        AccountCommunicationPermission saved = permissionCaptor.getValue();
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getEmail()).isTrue();
        assertThat(saved.getPushNotification()).isFalse();
    }

    @Test
    void should_initialize_permission_of_an_agent_with_email_and_push_notification_off() {
        when(accountRetrieveService.isAccountAgent(ACCOUNT_ID)).thenReturn(true);
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());

        accountCommunicationPermissionService.initialize(ACCOUNT_ID);

        ArgumentCaptor<AccountCommunicationPermission> permissionCaptor = ArgumentCaptor.forClass(AccountCommunicationPermission.class);
        verify(accountCommunicationPermissionRepository).save(permissionCaptor.capture());
        assertThat(permissionCaptor.getValue().getEmail()).isFalse();
        assertThat(permissionCaptor.getValue().getPushNotification()).isFalse();
    }

    @Test
    void should_refuse_to_update_permissions_of_an_agent() {
        when(accountRetrieveService.isAccountAgent(ACCOUNT_ID)).thenReturn(true);

        assertThatThrownBy(() -> accountCommunicationPermissionService.update(buildUpdateVo(Boolean.TRUE, Boolean.TRUE)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.agent-communication-permission-change-not-allowed");
        assertThatThrownBy(() -> accountCommunicationPermissionService.updatePushNotification(ACCOUNT_ID, Boolean.TRUE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.agent-communication-permission-change-not-allowed");

        verify(accountCommunicationPermissionRepository, never()).save(any(AccountCommunicationPermission.class));
    }

    @Test
    void should_throw_exception_when_permission_is_already_initialized() {
        AccountCommunicationPermission existing = buildPermission(Boolean.TRUE, Boolean.FALSE);
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> accountCommunicationPermissionService.initialize(ACCOUNT_ID))
                .isInstanceOf(BusinessException.class);

        verify(accountCommunicationPermissionRepository, never()).save(any(AccountCommunicationPermission.class));
    }

    @Test
    void should_retrieve_existing_permission() {
        AccountCommunicationPermission existing = buildPermission(Boolean.FALSE, Boolean.TRUE);
        AccountCommunicationPermissionDto accountCommunicationPermissionDto = new AccountCommunicationPermissionDto();
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(existing));
        when(accountCommunicationPermissionDtoConverter.convert(existing)).thenReturn(accountCommunicationPermissionDto);

        AccountCommunicationPermissionDto retrieved = accountCommunicationPermissionService.retrieve(ACCOUNT_ID);

        assertThat(retrieved).isSameAs(accountCommunicationPermissionDto);
        verify(accountCommunicationPermissionRepository, never()).save(any(AccountCommunicationPermission.class));
    }

    @Test
    void should_initialize_permission_when_retrieved_account_has_none() {
        AccountCommunicationPermissionDto accountCommunicationPermissionDto = new AccountCommunicationPermissionDto();
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(accountCommunicationPermissionRepository.save(any(AccountCommunicationPermission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountCommunicationPermissionDtoConverter.convert(any(AccountCommunicationPermission.class))).thenReturn(accountCommunicationPermissionDto);

        AccountCommunicationPermissionDto retrieved = accountCommunicationPermissionService.retrieve(ACCOUNT_ID);

        assertThat(retrieved).isSameAs(accountCommunicationPermissionDto);
        verify(accountCommunicationPermissionRepository).save(any(AccountCommunicationPermission.class));
    }

    @Test
    void should_update_email_and_push_notification_of_existing_permission() {
        AccountCommunicationPermission existing = buildPermission(Boolean.TRUE, Boolean.FALSE);
        UpdateAccountCommunicationPermissionsVo updateVo = buildUpdateVo(Boolean.FALSE, Boolean.TRUE);
        AccountCommunicationPermissionDto accountCommunicationPermissionDto = new AccountCommunicationPermissionDto();
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(existing));
        when(accountCommunicationPermissionRepository.save(existing)).thenReturn(existing);
        when(accountCommunicationPermissionDtoConverter.convert(existing)).thenReturn(accountCommunicationPermissionDto);

        AccountCommunicationPermissionDto updated = accountCommunicationPermissionService.update(updateVo);

        assertThat(updated).isSameAs(accountCommunicationPermissionDto);
        assertThat(existing.getEmail()).isFalse();
        assertThat(existing.getPushNotification()).isTrue();
        verify(accountCommunicationPermissionRepository, times(1)).save(existing);
    }

    @Test
    void should_create_and_update_permission_when_updated_account_has_none() {
        UpdateAccountCommunicationPermissionsVo updateVo = buildUpdateVo(Boolean.FALSE, Boolean.TRUE);
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.empty());
        when(accountCommunicationPermissionRepository.save(any(AccountCommunicationPermission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountCommunicationPermissionDtoConverter.convert(any(AccountCommunicationPermission.class))).thenReturn(new AccountCommunicationPermissionDto());

        accountCommunicationPermissionService.update(updateVo);

        ArgumentCaptor<AccountCommunicationPermission> permissionCaptor = ArgumentCaptor.forClass(AccountCommunicationPermission.class);
        verify(accountCommunicationPermissionRepository, times(2)).save(permissionCaptor.capture());
        List<AccountCommunicationPermission> savedPermissions = permissionCaptor.getAllValues();
        AccountCommunicationPermission lastSaved = savedPermissions.get(1);
        assertThat(lastSaved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(lastSaved.getEmail()).isFalse();
        assertThat(lastSaved.getPushNotification()).isTrue();
    }

    @Test
    void should_update_only_push_notification() {
        AccountCommunicationPermission existing = buildPermission(Boolean.FALSE, Boolean.FALSE);
        when(accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(Optional.of(existing));
        when(accountCommunicationPermissionRepository.save(existing)).thenReturn(existing);
        when(accountCommunicationPermissionDtoConverter.convert(existing)).thenReturn(new AccountCommunicationPermissionDto());

        accountCommunicationPermissionService.updatePushNotification(ACCOUNT_ID, Boolean.TRUE);

        assertThat(existing.getPushNotification()).isTrue();
        assertThat(existing.getEmail()).isFalse();
    }

    private AccountCommunicationPermission buildPermission(Boolean email, Boolean pushNotification) {
        AccountCommunicationPermission accountCommunicationPermission = new AccountCommunicationPermission();
        accountCommunicationPermission.setAccountId(ACCOUNT_ID);
        accountCommunicationPermission.setEmail(email);
        accountCommunicationPermission.setPushNotification(pushNotification);
        return accountCommunicationPermission;
    }

    private UpdateAccountCommunicationPermissionsVo buildUpdateVo(Boolean email, Boolean pushNotification) {
        UpdateAccountCommunicationPermissionsVo updateVo = new UpdateAccountCommunicationPermissionsVo();
        updateVo.setAccountId(ACCOUNT_ID);
        updateVo.setEmail(email);
        updateVo.setPushNotification(pushNotification);
        return updateVo;
    }
}
