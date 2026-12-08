package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.AccountRoleDtoConverter;
import co.jinear.core.model.dto.account.AccountRoleDto;
import co.jinear.core.model.entity.account.AccountRole;
import co.jinear.core.model.enumtype.account.RoleType;
import co.jinear.core.repository.AccountRoleRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountRoleServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final Long ACCOUNT_ROLE_ID = 42L;

    @Mock
    private AccountRoleRepository accountRoleRepository;
    @Mock
    private PassiveService passiveService;
    @Mock
    private AccountRoleDtoConverter accountRoleDtoConverter;

    private AccountRoleService accountRoleService;

    @BeforeEach
    void setUp() {
        accountRoleService = new AccountRoleService(
                accountRoleRepository,
                passiveService,
                accountRoleDtoConverter
        );
    }

    @Test
    void should_return_existing_role_without_saving_again() {
        AccountRole existing = buildAccountRole(RoleType.USER);
        AccountRoleDto accountRoleDto = new AccountRoleDto();
        when(accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, RoleType.USER)).thenReturn(Optional.of(existing));
        when(accountRoleDtoConverter.map(existing)).thenReturn(accountRoleDto);

        AccountRoleDto assigned = accountRoleService.assignRoleToAccount(ACCOUNT_ID, RoleType.USER);

        assertThat(assigned).isSameAs(accountRoleDto);
        verify(accountRoleRepository, never()).save(any(AccountRole.class));
    }

    @Test
    void should_save_new_role_when_account_does_not_have_it() {
        AccountRoleDto accountRoleDto = new AccountRoleDto();
        when(accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, RoleType.ADMIN)).thenReturn(Optional.empty());
        when(accountRoleRepository.save(any(AccountRole.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(accountRoleDtoConverter.map(any(AccountRole.class))).thenReturn(accountRoleDto);

        AccountRoleDto assigned = accountRoleService.assignRoleToAccount(ACCOUNT_ID, RoleType.ADMIN);

        assertThat(assigned).isSameAs(accountRoleDto);
        ArgumentCaptor<AccountRole> roleCaptor = ArgumentCaptor.forClass(AccountRole.class);
        verify(accountRoleRepository).save(roleCaptor.capture());
        assertThat(roleCaptor.getValue().getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(roleCaptor.getValue().getRole()).isEqualTo(RoleType.ADMIN);
    }

    @Test
    void should_retain_existing_role_with_system_action_passive() {
        AccountRole existing = buildAccountRole(RoleType.ADMIN);
        when(accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, RoleType.ADMIN)).thenReturn(Optional.of(existing));
        when(passiveService.createSystemActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);
        when(accountRoleRepository.save(existing)).thenReturn(existing);

        accountRoleService.retainRoleFromAccount(ACCOUNT_ID, RoleType.ADMIN);

        assertThat(existing.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(accountRoleRepository).save(existing);
    }

    @Test
    void should_do_nothing_when_retained_role_does_not_exist() {
        when(accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull(ACCOUNT_ID, RoleType.ADMIN)).thenReturn(Optional.empty());

        accountRoleService.retainRoleFromAccount(ACCOUNT_ID, RoleType.ADMIN);

        verifyNoInteractions(passiveService);
        verify(accountRoleRepository, never()).save(any(AccountRole.class));
    }

    @Test
    void should_collect_authorities_of_all_active_roles() {
        when(accountRoleRepository.findAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(List.of(buildAccountRole(RoleType.USER), buildAccountRole(RoleType.SERVICE)));

        Collection<GrantedAuthority> authorities = accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID);

        assertThat(authorities).extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_USER", "ROLE_SERVICE")
                .doesNotContain("ROLE_ADMIN");
        assertThat(authorities).hasSize(1 + 1 + RoleType.SERVICE.getPermissions().size());
    }

    @Test
    void should_return_no_authorities_when_account_has_no_role() {
        when(accountRoleRepository.findAllByAccountIdAndPassiveIdIsNull(ACCOUNT_ID)).thenReturn(List.of());

        Collection<GrantedAuthority> authorities = accountRoleService.retrieveAccountAuthorities(ACCOUNT_ID);

        assertThat(authorities).isEmpty();
    }

    @Test
    void should_retrieve_all_active_accounts_with_role() {
        AccountRole accountRole = buildAccountRole(RoleType.ADMIN);
        when(accountRoleRepository.findAllByRoleAndPassiveIdIsNullAndAccount_PassiveIdIsNull(RoleType.ADMIN)).thenReturn(List.of(accountRole));

        List<AccountRole> accountRoles = accountRoleService.retrieveAllWithRole(RoleType.ADMIN);

        assertThat(accountRoles).containsExactly(accountRole);
    }

    private AccountRole buildAccountRole(RoleType roleType) {
        AccountRole accountRole = new AccountRole();
        accountRole.setAccountRoleId(ACCOUNT_ROLE_ID);
        accountRole.setAccountId(ACCOUNT_ID);
        accountRole.setRole(roleType);
        return accountRole;
    }
}
