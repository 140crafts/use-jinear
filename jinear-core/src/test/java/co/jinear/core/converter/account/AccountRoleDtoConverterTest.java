package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.account.AccountRoleDto;
import co.jinear.core.model.entity.account.AccountRole;
import co.jinear.core.model.enumtype.account.RoleType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class AccountRoleDtoConverterTest extends BaseTest {

    private final AccountRoleDtoConverter accountRoleDtoConverter = Mappers.getMapper(AccountRoleDtoConverter.class);

    @Test
    void should_map() {
        AccountRole accountRole = new AccountRole();
        accountRole.setAccountRoleId(42L);
        accountRole.setAccountId("account-1");
        accountRole.setRole(RoleType.ADMIN);

        AccountRoleDto accountRoleDto = accountRoleDtoConverter.map(accountRole);

        assertThat(accountRoleDto.getRole()).isEqualTo(RoleType.ADMIN);
    }
}
